package com.ronnyapps.ronnybrowser.media

import org.json.JSONObject
import java.util.UUID

enum class MediaKind {
    VIDEO_DIRECT,
    AUDIO_DIRECT,
    HLS,
    DASH
}

data class HlsQualityOption(
    val id: String = UUID.randomUUID().toString(),
    val label: String,
    val resolution: String,
    val height: Int,
    val bandwidthBps: Long,
    val estimatedSizeBytes: Long,
    val streamUrl: String,
    val durationMs: Long,
    val isDrmProtected: Boolean = false,
    val codecs: String = ""
)

data class DetectedMedia(
    val id: String = UUID.randomUUID().toString(),
    val url: String,
    val title: String,
    val pageUrl: String,
    val kind: MediaKind,
    val mimeType: String,
    val extension: String,
    val headers: Map<String, String> = emptyMap(),
    val posterUrl: String? = null,
    val durationMs: Long = 0L,
    val width: Int = 0,
    val height: Int = 0,
    val contentLengthBytes: Long = 0L,
    val isDrmProtected: Boolean = false,
    val detectedAt: Long = System.currentTimeMillis()
) {
    val formatBadge: String
        get() = when (kind) {
            MediaKind.HLS -> "HLS"
            MediaKind.DASH -> "DASH"
            MediaKind.AUDIO_DIRECT -> extension.uppercase().ifBlank { "AUDIO" }
            MediaKind.VIDEO_DIRECT -> extension.uppercase().ifBlank { "VIDEO" }
        }

    val isAudio: Boolean
        get() = kind == MediaKind.AUDIO_DIRECT

    val resolutionLabel: String
        get() = when {
            height >= 2160 -> "4K"
            height >= 1440 -> "1440p"
            height >= 1080 -> "1080p"
            height >= 720 -> "720p"
            height >= 480 -> "480p"
            height >= 360 -> "360p"
            height > 0 -> "${height}p"
            else -> ""
        }

    fun headersToJson(): String {
        val obj = JSONObject()
        headers.forEach { (k, v) -> if (v.isNotBlank()) obj.put(k, v) }
        return obj.toString()
    }

    companion object {
        fun headersFromJson(json: String?): Map<String, String> {
            if (json.isNullOrBlank()) return emptyMap()
            return try {
                val obj = JSONObject(json)
                buildMap {
                    val keys = obj.keys()
                    while (keys.hasNext()) {
                        val k = keys.next()
                        val v = obj.optString(k)
                        if (v.isNotBlank()) put(k, v)
                    }
                }
            } catch (_: Exception) {
                emptyMap()
            }
        }
    }
}
