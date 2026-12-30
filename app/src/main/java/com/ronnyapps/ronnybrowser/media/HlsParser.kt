package com.ronnyapps.ronnybrowser.media

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Request
import java.net.URI
import java.util.Locale

data class HlsSegment(
    val index: Int,
    val url: String,
    val durationSec: Double,
    val keyMethod: String = "NONE",
    val keyUri: String? = null,
    val keyIvHex: String? = null,
    val mediaSequence: Long = 0L
)

data class ParsedMediaPlaylist(
    val playlistUrl: String,
    val targetDurationSec: Double,
    val totalDurationMs: Long,
    val isDrmProtected: Boolean,
    val isFmp4: Boolean,
    val initMapUrl: String? = null,
    val initKeyMethod: String = "NONE",
    val initKeyUri: String? = null,
    val initKeyIvHex: String? = null,
    val segments: List<HlsSegment>,
    val drmReason: String? = null
)

data class HlsInspectResult(
    val qualities: List<HlsQualityOption>,
    val isDrmProtected: Boolean,
    val totalDurationMs: Long,
    val errorMessage: String? = null
)

object HlsParser {

    suspend fun inspectPlaylist(
        url: String,
        headers: Map<String, String>
    ): HlsInspectResult = withContext(Dispatchers.IO) {
        val text = fetchText(url, headers)
            ?: return@withContext HlsInspectResult(
                qualities = emptyList(),
                isDrmProtected = false,
                totalDurationMs = 0L,
                errorMessage = "Could not fetch playlist."
            )

        if (!text.contains("#EXTM3U")) {
            return@withContext HlsInspectResult(
                qualities = emptyList(),
                isDrmProtected = false,
                totalDurationMs = 0L,
                errorMessage = "Invalid HLS manifest."
            )
        }

        if (MediaSniffer.containsDrmMarker(text)) {
            return@withContext HlsInspectResult(
                qualities = emptyList(),
                isDrmProtected = true,
                totalDurationMs = 0L,
                errorMessage = "DRM-protected stream (Widevine/PlayReady/FairPlay) cannot be downloaded."
            )
        }

        if (text.contains("#EXT-X-STREAM-INF")) {
            val variants = parseMasterVariants(url, text)
            if (variants.isEmpty()) {
                return@withContext HlsInspectResult(
                    qualities = emptyList(),
                    isDrmProtected = false,
                    totalDurationMs = 0L,
                    errorMessage = "No playable video qualities found."
                )
            }
            // Inspect top variant playlist once to estimate duration & verify DRM
            val samplePlaylist = fetchText(variants.first().streamUrl, headers)
            var durationMs = 0L
            var isDrm = false
            if (samplePlaylist != null) {
                if (MediaSniffer.containsDrmMarker(samplePlaylist)) {
                    isDrm = true
                } else {
                    durationMs = parseTotalDurationMs(samplePlaylist)
                }
            }
            val updated = variants.map { v ->
                val estBytes = if (durationMs > 0L && v.bandwidthBps > 0L) {
                    (v.bandwidthBps / 8L) * (durationMs / 1000L)
                } else {
                    0L
                }
                v.copy(
                    durationMs = durationMs,
                    estimatedSizeBytes = estBytes,
                    isDrmProtected = isDrm
                )
            }.sortedWith(compareByDescending<HlsQualityOption> { it.height }.thenByDescending { it.bandwidthBps })

            return@withContext HlsInspectResult(
                qualities = updated,
                isDrmProtected = isDrm,
                totalDurationMs = durationMs
            )
        } else {
            val media = parseMediaPlaylist(url, text)
            val estBytes = if (media.totalDurationMs > 0) 0L else 0L
            val single = HlsQualityOption(
                label = "Default Quality",
                resolution = "Auto",
                height = 0,
                bandwidthBps = 0L,
                estimatedSizeBytes = estBytes,
                streamUrl = url,
                durationMs = media.totalDurationMs,
                isDrmProtected = media.isDrmProtected
            )
            return@withContext HlsInspectResult(
                qualities = listOf(single),
                isDrmProtected = media.isDrmProtected,
                totalDurationMs = media.totalDurationMs,
                errorMessage = media.drmReason
            )
        }
    }

    suspend fun fetchAndParseMediaPlaylist(
        url: String,
        headers: Map<String, String>
    ): ParsedMediaPlaylist? = withContext(Dispatchers.IO) {
        val text = fetchText(url, headers) ?: return@withContext null
        if (text.contains("#EXT-X-STREAM-INF")) {
            val best = parseMasterVariants(url, text)
                .maxWithOrNull(compareBy<HlsQualityOption> { it.height }.thenBy { it.bandwidthBps })
                ?: return@withContext null
            val childText = fetchText(best.streamUrl, headers) ?: return@withContext null
            return@withContext parseMediaPlaylist(best.streamUrl, childText)
        }
        parseMediaPlaylist(url, text)
    }

    private fun parseMasterVariants(baseUrl: String, content: String): List<HlsQualityOption> {
        val lines = content.lines().map { it.trim() }.filter { it.isNotEmpty() }
        val results = mutableListOf<HlsQualityOption>()
        var i = 0
        while (i < lines.size) {
            val line = lines[i]
            if (line.startsWith("#EXT-X-STREAM-INF:")) {
                val attrs = line.removePrefix("#EXT-X-STREAM-INF:")
                val bandwidth = extractAttr(attrs, "AVERAGE-BANDWIDTH")?.toLongOrNull()
                    ?: extractAttr(attrs, "BANDWIDTH")?.toLongOrNull() ?: 0L
                val resolution = extractAttr(attrs, "RESOLUTION").orEmpty()
                val height = resolution.substringAfter('x', "").substringAfter('X', "").toIntOrNull() ?: 0
                val codecs = extractAttr(attrs, "CODECS")?.trim('"').orEmpty()
                val name = extractAttr(attrs, "NAME")?.trim('"').orEmpty()

                var nextUri: String? = null
                var j = i + 1
                while (j < lines.size) {
                    if (!lines[j].startsWith("#")) {
                        nextUri = lines[j]
                        break
                    }
                    j++
                }
                if (!nextUri.isNullOrBlank()) {
                    val resolved = resolveUrl(baseUrl, nextUri)
                    val label = when {
                        height >= 2160 -> "4K (${height}p)"
                        height >= 1440 -> "1440p QHD"
                        height >= 1080 -> "1080p Full HD"
                        height >= 720 -> "720p HD"
                        height >= 480 -> "480p SD"
                        height >= 360 -> "360p"
                        height > 0 -> "${height}p"
                        name.isNotBlank() -> name
                        bandwidth > 0 -> "${bandwidth / 1000} kbps"
                        else -> "Stream ${results.size + 1}"
                    }
                    results.add(
                        HlsQualityOption(
                            label = label,
                            resolution = resolution.ifBlank { "${bandwidth / 1000} kbps" },
                            height = height,
                            bandwidthBps = bandwidth,
                            estimatedSizeBytes = 0L,
                            streamUrl = resolved,
                            durationMs = 0L,
                            codecs = codecs
                        )
                    )
                    i = j
                }
            }
            i++
        }
        return results.distinctBy { it.streamUrl }
    }

    fun parseMediaPlaylist(baseUrl: String, content: String): ParsedMediaPlaylist {
        val lines = content.lines().map { it.trim() }.filter { it.isNotEmpty() }
        var targetDuration = 6.0
        var mediaSequence = 0L
        var currentKeyMethod = "NONE"
        var currentKeyUri: String? = null
        var currentKeyIv: String? = null
        var isDrm = false
        var drmReason: String? = null
        var initMapUrl: String? = null
        var initKeyMethod = "NONE"
        var initKeyUri: String? = null
        var initKeyIv: String? = null
        var pendingDuration = 0.0
        var totalDuration = 0.0
        val segments = mutableListOf<HlsSegment>()

        for (line in lines) {
            when {
                line.startsWith("#EXT-X-TARGETDURATION:") -> {
                    targetDuration = line.substringAfter(':').trim().toDoubleOrNull() ?: 6.0
                }
                line.startsWith("#EXT-X-MEDIA-SEQUENCE:") -> {
                    mediaSequence = line.substringAfter(':').trim().toLongOrNull() ?: 0L
                }
                line.startsWith("#EXT-X-KEY:") -> {
                    val attrs = line.removePrefix("#EXT-X-KEY:")
                    val method = extractAttr(attrs, "METHOD")?.uppercase(Locale.ROOT) ?: "NONE"
                    val keyFormat = extractAttr(attrs, "KEYFORMAT")?.trim('"')?.lowercase(Locale.ROOT).orEmpty()
                    val uri = extractAttr(attrs, "URI")?.trim('"')
                    val iv = extractAttr(attrs, "IV")

                    val unsupportedFormat = keyFormat.isNotEmpty() && keyFormat != "identity"
                    val unsupportedMethod = method != "NONE" && method != "AES-128"
                    if (unsupportedFormat || unsupportedMethod || (uri != null && MediaSniffer.containsDrmMarker(uri))) {
                        isDrm = true
                        drmReason = "DRM encryption ($method) is not supported for offline download."
                    } else {
                        currentKeyMethod = method
                        currentKeyUri = uri?.let { resolveUrl(baseUrl, it) }
                        currentKeyIv = iv
                    }
                }
                line.startsWith("#EXT-X-MAP:") -> {
                    val attrs = line.removePrefix("#EXT-X-MAP:")
                    val uri = extractAttr(attrs, "URI")?.trim('"')
                    if (!uri.isNullOrBlank()) {
                        initMapUrl = resolveUrl(baseUrl, uri)
                        initKeyMethod = currentKeyMethod
                        initKeyUri = currentKeyUri
                        initKeyIv = currentKeyIv
                    }
                }
                line.startsWith("#EXTINF:") -> {
                    pendingDuration = line.removePrefix("#EXTINF:")
                        .substringBefore(',')
                        .trim()
                        .toDoubleOrNull() ?: 0.0
                }
                !line.startsWith("#") -> {
                    val segUrl = resolveUrl(baseUrl, line)
                    segments.add(
                        HlsSegment(
                            index = segments.size,
                            url = segUrl,
                            durationSec = pendingDuration,
                            keyMethod = currentKeyMethod,
                            keyUri = currentKeyUri,
                            keyIvHex = currentKeyIv,
                            mediaSequence = mediaSequence + segments.size
                        )
                    )
                    totalDuration += pendingDuration
                    pendingDuration = 0.0
                }
            }
        }

        return ParsedMediaPlaylist(
            playlistUrl = baseUrl,
            targetDurationSec = targetDuration,
            totalDurationMs = (totalDuration * 1000.0).toLong(),
            isDrmProtected = isDrm,
            isFmp4 = initMapUrl != null,
            initMapUrl = initMapUrl,
            initKeyMethod = initKeyMethod,
            initKeyUri = initKeyUri,
            initKeyIvHex = initKeyIv,
            segments = segments,
            drmReason = drmReason
        )
    }

    private fun parseTotalDurationMs(playlistContent: String): Long {
        var total = 0.0
        for (line in playlistContent.lineSequence()) {
            val t = line.trim()
            if (t.startsWith("#EXTINF:")) {
                total += t.removePrefix("#EXTINF:").substringBefore(',').trim().toDoubleOrNull() ?: 0.0
            }
        }
        return (total * 1000.0).toLong()
    }

    private fun extractAttr(attrs: String, key: String): String? {
        val regex = Regex("""(?:^|,)\s*$key=("[^"]*"|[^,]*)""")
        return regex.find(attrs)?.groupValues?.getOrNull(1)?.trim()
    }

    private fun resolveUrl(baseUrl: String, relativeOrAbsolute: String): String {
        return try {
            if (relativeOrAbsolute.startsWith("http://") || relativeOrAbsolute.startsWith("https://")) {
                relativeOrAbsolute
            } else {
                URI(baseUrl).resolve(relativeOrAbsolute).toString()
            }
        } catch (_: Exception) {
            relativeOrAbsolute
        }
    }

    private fun fetchText(url: String, headers: Map<String, String>): String? {
        return try {
            val req = Request.Builder()
                .url(url)
                .get()
                .apply { MediaHttpClient.applyHeaders(this, headers) }
                .build()
            MediaHttpClient.client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return null
                resp.body?.string()
            }
        } catch (_: Exception) {
            null
        }
    }
}
