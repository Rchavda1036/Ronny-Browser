package com.ronnyapps.ronnybrowser.core

import android.net.Uri
import android.util.Patterns
import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import java.util.Locale
import kotlin.math.abs

object SmartUrlUtils {
    const val HOME_URL = "about:home"
    const val DEFAULT_SEARCH_ENGINE = "https://www.google.com/search?q="

    fun isHomeUrl(url: String?): Boolean {
        return url.isNullOrBlank() || url == HOME_URL || url == "about:blank"
    }

    fun resolveInput(
        rawInput: String,
        searchEngineBase: String = DEFAULT_SEARCH_ENGINE,
        safeSearchOff: Boolean = true
    ): String {
        val trimmed = rawInput.trim()
        if (trimmed.isEmpty()) return HOME_URL
        if (trimmed == HOME_URL) return HOME_URL

        val lower = trimmed.lowercase(Locale.ROOT)
        if (lower.startsWith("http://") || lower.startsWith("https://")) {
            return if (safeSearchOff) rewriteGoogleSafeSearchOff(trimmed) ?: trimmed else trimmed
        }
        if (lower.startsWith("file://") || lower.startsWith("about:")) {
            return trimmed
        }

        val hasSpaces = trimmed.contains(' ')
        if (!hasSpaces) {
            val isLocalhost = lower == "localhost" || lower.startsWith("localhost:") || lower.startsWith("localhost/")
            val looksLikeIp = Regex("^\\d{1,3}(\\.\\d{1,3}){3}(:\\d+)?(/.*)?$").matches(trimmed)
            val looksLikeDomain = trimmed.contains('.') &&
                !trimmed.startsWith('.') &&
                !trimmed.endsWith('.') &&
                Patterns.WEB_URL.matcher("https://$trimmed").matches()

            if (isLocalhost || looksLikeIp) {
                return "http://$trimmed"
            }
            if (looksLikeDomain) {
                val url = "https://$trimmed"
                return if (safeSearchOff) rewriteGoogleSafeSearchOff(url) ?: url else url
            }
        }

        val encoded = URLEncoder.encode(trimmed, StandardCharsets.UTF_8.name())
        val suffix = if (safeSearchOff && searchEngineBase.contains("google.", ignoreCase = true)) "&safe=off" else ""
        return "$searchEngineBase$encoded$suffix"
    }

    /**
     * Returns a rewritten URL with safe=off if `url` is a Google Search results page
     * whose `safe` query parameter is missing or not equal to "off"; returns null otherwise.
     */
    fun rewriteGoogleSafeSearchOff(url: String?): String? {
        if (url.isNullOrBlank()) return null
        return try {
            val uri = Uri.parse(url)
            val scheme = uri.scheme?.lowercase(Locale.ROOT) ?: return null
            if (scheme != "http" && scheme != "https") return null
            val host = uri.host?.lowercase(Locale.ROOT) ?: return null
            val isGoogleHost = host == "google.com" ||
                Regex("^(?:[a-z0-9-]+\\.)?google\\.(?:[a-z]{2,3})(?:\\.[a-z]{2})?$").matches(host)
            if (!isGoogleHost) return null
            val path = uri.path?.lowercase(Locale.ROOT).orEmpty()
            if (path != "/search" && !path.startsWith("/search/")) return null

            val currentSafe = uri.getQueryParameter("safe")
            if (currentSafe.equals("off", ignoreCase = true)) return null

            // Preserve all other query parameters cleanly, replacing/appending safe=off
            val builder = uri.buildUpon().clearQuery()
            for (name in uri.queryParameterNames) {
                if (!name.equals("safe", ignoreCase = true)) {
                    for (value in uri.getQueryParameters(name)) {
                        builder.appendQueryParameter(name, value)
                    }
                }
            }
            builder.appendQueryParameter("safe", "off")
            builder.build().toString()
        } catch (_: Exception) {
            null
        }
    }

    fun isGoogleSearchUrl(url: String?): Boolean {
        if (url.isNullOrBlank()) return false
        return try {
            val uri = Uri.parse(url)
            val host = uri.host?.lowercase(Locale.ROOT) ?: return false
            val isGoogle = host == "google.com" ||
                Regex("^(?:[a-z0-9-]+\\.)?google\\.(?:[a-z]{2,3})(?:\\.[a-z]{2})?$").matches(host)
            val path = uri.path?.lowercase(Locale.ROOT).orEmpty()
            isGoogle && (path == "/search" || path.startsWith("/search/"))
        } catch (_: Exception) {
            false
        }
    }

    fun extractHost(url: String?): String {
        if (url.isNullOrBlank() || isHomeUrl(url)) return ""
        return try {
            val uri = Uri.parse(url)
            (uri.host ?: "").removePrefix("www.").lowercase(Locale.ROOT)
        } catch (_: Exception) {
            ""
        }
    }

    fun extractDisplayUrl(url: String?): String {
        if (isHomeUrl(url)) return ""
        val host = extractHost(url)
        return if (host.isNotBlank()) host else url.orEmpty()
    }

    fun isSecure(url: String?): Boolean {
        return url?.startsWith("https://", ignoreCase = true) == true
    }

    fun sanitizeFileName(raw: String, fallback: String = "video"): String {
        val cleaned = raw
            .replace(Regex("[\\\\/:*?\"<>|\\p{Cntrl}]"), "_")
            .replace(Regex("\\s+"), " ")
            .trim()
            .trim('.')
        return if (cleaned.isBlank()) fallback else cleaned.take(120)
    }

    fun colorForHost(hostOrTitle: String): Long {
        val palette = listOf(
            0xFF3B82F6L,
            0xFF10B981L,
            0xFF22D3EEL,
            0xFFA855F7L,
            0xFFF43F5EL,
            0xFFF59E0BL,
            0xFFEC4899L,
            0xFF6366F1L,
            0xFF14B8A6L,
            0xFF64748BL
        )
        val idx = abs(hostOrTitle.hashCode()) % palette.size
        return palette[idx]
    }
}

object FormatUtils {
    fun formatBytes(bytes: Long): String {
        if (bytes <= 0L) return "0 B"
        val kb = 1024.0
        val mb = kb * 1024.0
        val gb = mb * 1024.0
        return when {
            bytes >= gb -> String.format(Locale.US, "%.2f GB", bytes / gb)
            bytes >= mb -> String.format(Locale.US, "%.1f MB", bytes / mb)
            bytes >= kb -> String.format(Locale.US, "%.0f KB", bytes / kb)
            else -> "$bytes B"
        }
    }

    fun formatSpeed(bytesPerSec: Long): String {
        if (bytesPerSec <= 0L) return "0 KB/s"
        return "${formatBytes(bytesPerSec)}/s"
    }

    fun formatDuration(ms: Long): String {
        if (ms <= 0L) return "00:00"
        val totalSeconds = ms / 1000L
        val hours = totalSeconds / 3600L
        val minutes = (totalSeconds % 3600L) / 60L
        val seconds = totalSeconds % 60L
        return if (hours > 0) {
            String.format(Locale.US, "%d:%02d:%02d", hours, minutes, seconds)
        } else {
            String.format(Locale.US, "%02d:%02d", minutes, seconds)
        }
    }

    fun formatEta(remainingBytes: Long, speedBytesPerSec: Long): String {
        if (remainingBytes <= 0L || speedBytesPerSec <= 0L) return ""
        val secs = remainingBytes / speedBytesPerSec
        return when {
            secs < 60 -> "${secs}s left"
            secs < 3600 -> "${secs / 60}m ${secs % 60}s left"
            else -> "${secs / 3600}h ${(secs % 3600) / 60}m left"
        }
    }
}
