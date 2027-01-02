package com.ronnyapps.ronnybrowser.media

import android.net.Uri
import android.webkit.CookieManager
import com.ronnyapps.ronnybrowser.core.SmartUrlUtils
import okhttp3.ConnectionPool
import okhttp3.Dispatcher
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Request
import java.util.Locale
import java.util.concurrent.TimeUnit

object MediaHttpClient {
    val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .followRedirects(true)
            .followSslRedirects(true)
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(25, TimeUnit.SECONDS)
            .retryOnConnectionFailure(true)
            .build()
    }

    val downloadClient: OkHttpClient by lazy {
        val dispatcher = Dispatcher().apply {
            maxRequests = 64
            maxRequestsPerHost = 16
        }
        OkHttpClient.Builder()
            .dispatcher(dispatcher)
            .connectionPool(ConnectionPool(16, 5, TimeUnit.MINUTES))
            // Force HTTP/1.1 so each parallel range worker opens its own TCP connection
            .protocols(listOf(Protocol.HTTP_1_1))
            .followRedirects(true)
            .followSslRedirects(true)
            .connectTimeout(30, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .writeTimeout(30, TimeUnit.SECONDS)
            .retryOnConnectionFailure(true)
            .build()
    }

    fun applyHeaders(builder: Request.Builder, headers: Map<String, String>) {
        headers.forEach { (key, value) ->
            if (key.isNotBlank() && value.isNotBlank() && !key.equals("Host", ignoreCase = true) &&
                !key.equals("Content-Length", ignoreCase = true)
            ) {
                val safeKey = key.trim()
                val safeVal = value.replace("\r", " ").replace("\n", " ").trim()
                if (safeKey.isNotEmpty() && safeVal.isNotEmpty()) {
                    runCatching { builder.header(safeKey, safeVal) }
                }
            }
        }
    }
}

object MediaSniffer {
    private val videoExtensions = setOf("mp4", "webm", "mkv", "m4v", "mov", "3gp")
    private val audioExtensions = setOf("mp3", "m4a", "aac", "ogg", "wav", "flac", "opus")
    private val ignoredExtensions = setOf(
        "ts", "m4s", "cmfv", "cmfa", "key", "vtt", "srt", "ass", "jpg", "jpeg", "png",
        "webp", "gif", "svg", "css", "js", "woff", "woff2", "ttf", "json", "html", "ico"
    )

    private val drmMarkers = listOf(
        "com.widevine",
        "edef8ba9-79d6-4ace-a3c8-27dcd51d21ed",
        "com.microsoft.playready",
        "9a04f079-9840-4286-ab92-e65be0885f95",
        "com.apple.streamingkeydelivery",
        "skd://",
        "sample-aes"
    )

    fun captureHeaders(
        mediaUrl: String,
        pageUrl: String,
        requestHeaders: Map<String, String>,
        userAgent: String
    ): Map<String, String> {
        val map = linkedMapOf<String, String>()
        // Preserve useful request headers
        val ua = requestHeaders["User-Agent"] ?: requestHeaders["user-agent"] ?: userAgent
        if (ua.isNotBlank()) map["User-Agent"] = ua

        val referer = requestHeaders["Referer"] ?: requestHeaders["referer"] ?: pageUrl
        if (referer.startsWith("http", ignoreCase = true)) {
            map["Referer"] = referer
        }

        val origin = requestHeaders["Origin"] ?: requestHeaders["origin"] ?: deriveOrigin(referer)
        if (!origin.isNullOrBlank()) map["Origin"] = origin

        val cookie = try {
            CookieManager.getInstance().getCookie(mediaUrl)
                ?: if (pageUrl.startsWith("http", ignoreCase = true)) {
                    CookieManager.getInstance().getCookie(pageUrl)
                } else null
        } catch (_: Exception) {
            null
        }
        val reqCookie = requestHeaders["Cookie"] ?: requestHeaders["cookie"]
        val finalCookie = reqCookie?.takeIf { it.isNotBlank() } ?: cookie
        if (!finalCookie.isNullOrBlank()) {
            map["Cookie"] = finalCookie
        }

        return map
    }

    private fun deriveOrigin(url: String): String? {
        return try {
            val uri = Uri.parse(url)
            val scheme = uri.scheme ?: return null
            val host = uri.host ?: return null
            val port = if (uri.port > 0 && uri.port != 80 && uri.port != 443) ":${uri.port}" else ""
            "$scheme://$host$port"
        } catch (_: Exception) {
            null
        }
    }

    fun classifyUrl(url: String, mimeHint: String? = null): Triple<MediaKind, String, String>? {
        val lowerUrl = url.lowercase(Locale.ROOT)
        if (!lowerUrl.startsWith("http://") && !lowerUrl.startsWith("https://")) return null
        if (lowerUrl.contains("doubleclick.net") || lowerUrl.contains("googlesyndication")) return null

        val path = try {
            Uri.parse(url).path?.lowercase(Locale.ROOT).orEmpty()
        } catch (_: Exception) {
            lowerUrl.substringBefore('?')
        }
        val ext = path.substringAfterLast('.', "").takeIf { extCandidate ->
            extCandidate.length in 2..5 && extCandidate.all { it.isLetterOrDigit() }
        }.orEmpty()

        if (ext in ignoredExtensions) return null

        val mime = mimeHint?.lowercase(Locale.ROOT)?.substringBefore(';')?.trim().orEmpty()

        // HLS detection
        if (ext == "m3u8" || mime == "application/vnd.apple.mpegurl" || mime == "application/x-mpegurl" ||
            lowerUrl.contains(".m3u8?") || lowerUrl.contains("/m3u8") || lowerUrl.contains("format=m3u8")
        ) {
            return Triple(MediaKind.HLS, "application/vnd.apple.mpegurl", "m3u8")
        }

        // DASH detection
        if (ext == "mpd" || mime == "application/dash+xml" || lowerUrl.contains(".mpd?")) {
            return Triple(MediaKind.DASH, "application/dash+xml", "mpd")
        }

        // Direct Video detection
        if (ext in videoExtensions) {
            val resolvedMime = when (ext) {
                "webm" -> "video/webm"
                "mkv" -> "video/x-matroska"
                "mov" -> "video/quicktime"
                else -> "video/mp4"
            }
            return Triple(MediaKind.VIDEO_DIRECT, resolvedMime, ext)
        }
        if (mime.startsWith("video/") && !mime.contains("mp2t")) {
            val guessedExt = when {
                mime.contains("webm") -> "webm"
                mime.contains("matroska") -> "mkv"
                mime.contains("quicktime") -> "mov"
                else -> "mp4"
            }
            return Triple(MediaKind.VIDEO_DIRECT, mime, guessedExt)
        }

        // Direct Audio detection
        if (ext in audioExtensions) {
            val resolvedMime = when (ext) {
                "mp3" -> "audio/mpeg"
                "m4a", "aac" -> "audio/mp4"
                "ogg", "opus" -> "audio/ogg"
                "flac" -> "audio/flac"
                "wav" -> "audio/wav"
                else -> "audio/mpeg"
            }
            return Triple(MediaKind.AUDIO_DIRECT, resolvedMime, ext)
        }
        if (mime.startsWith("audio/")) {
            val guessedExt = when {
                mime.contains("mpeg") -> "mp3"
                mime.contains("ogg") -> "ogg"
                mime.contains("flac") -> "flac"
                mime.contains("wav") -> "wav"
                else -> "m4a"
            }
            return Triple(MediaKind.AUDIO_DIRECT, mime, guessedExt)
        }

        // Skip tiny ad beacon patterns
        if (lowerUrl.contains("mime=video") || lowerUrl.contains("/videoplayback")) {
            return Triple(MediaKind.VIDEO_DIRECT, "video/mp4", "mp4")
        }

        return null
    }

    val BLOCKED_DOWNLOAD_DOMAINS = setOf(
        "youtube.com",
        "youtu.be",
        "m.youtube.com",
        "netflix.com",
        "primevideo.com",
        "hotstar.com",
        "jiocinema.com",
        "disneyplus.com",
        "hulu.com",
        "max.com",
        "sonyliv.com",
        "zee5.com"
    )

    fun isDownloadBlockedUrl(pageUrl: String?): Boolean {
        if (pageUrl.isNullOrBlank()) return false
        return try {
            val uri = Uri.parse(pageUrl)
            val host = uri.host?.lowercase(Locale.ROOT)?.removePrefix("www.") ?: return false
            val path = uri.path?.lowercase(Locale.ROOT).orEmpty()
            if (BLOCKED_DOWNLOAD_DOMAINS.any { host == it || host.endsWith(".$it") }) {
                return true
            }
            // Amazon Prime Video nested path
            if ((host == "amazon.com" || host.endsWith(".amazon.com") || host.contains(".amazon.")) &&
                path.startsWith("/gp/video")
            ) {
                return true
            }
            false
        } catch (_: Exception) {
            false
        }
    }

    fun buildCandidate(
        url: String,
        pageUrl: String,
        pageTitle: String,
        requestHeaders: Map<String, String>,
        userAgent: String,
        mimeHint: String? = null,
        posterUrl: String? = null,
        durationMs: Long = 0L,
        width: Int = 0,
        height: Int = 0,
        isDrm: Boolean = false
    ): DetectedMedia? {
        if (isDownloadBlockedUrl(pageUrl) || isDownloadBlockedUrl(url)) return null
        val (kind, mime, ext) = classifyUrl(url, mimeHint) ?: return null
        val headers = captureHeaders(url, pageUrl, requestHeaders, userAgent)
        val rawTitle = pageTitle.trim().takeIf { it.isNotBlank() && it != "about:home" }
            ?: url.substringAfterLast('/').substringBefore('?').substringBeforeLast('.')
        val title = SmartUrlUtils.sanitizeFileName(rawTitle, "Media Stream")

        return DetectedMedia(
            url = url,
            title = title,
            pageUrl = pageUrl,
            kind = kind,
            mimeType = mime,
            extension = ext,
            headers = headers,
            posterUrl = posterUrl?.takeIf { it.startsWith("http") },
            durationMs = durationMs,
            width = width,
            height = height,
            isDrmProtected = isDrm
        )
    }

    fun canonicalKey(url: String): String {
        return try {
            val uri = Uri.parse(url)
            val base = "${uri.scheme}://${uri.host}${uri.path}"
            val query = uri.query?.take(120) ?: ""
            // Keep token/id differences minimal while distinguishing quality URLs
            if (base.endsWith(".m3u8") || base.endsWith(".mpd")) base else "$base?$query"
        } catch (_: Exception) {
            url
        }
    }

    fun containsDrmMarker(content: String): Boolean {
        val lower = content.lowercase(Locale.ROOT)
        return drmMarkers.any { lower.contains(it) }
    }

    fun probeContentLength(url: String, headers: Map<String, String>): Long {
        return try {
            val req = Request.Builder()
                .url(url)
                .head()
                .apply { MediaHttpClient.applyHeaders(this, headers) }
                .build()
            MediaHttpClient.client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return 0L
                val contentType = resp.header("Content-Type")?.lowercase(Locale.ROOT).orEmpty()
                if (contentType.contains("text/html")) return -1L
                resp.header("Content-Length")?.toLongOrNull() ?: 0L
            }
        } catch (_: Exception) {
            0L
        }
    }
}
