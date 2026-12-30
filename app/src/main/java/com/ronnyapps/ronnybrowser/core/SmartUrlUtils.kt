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

    fun resolveInput(rawInput: String, searchEngineBase: String = DEFAULT_SEARCH_ENGINE): String {
        val trimmed = rawInput.trim()
        if (trimmed.isEmpty()) return HOME_URL
        if (trimmed == HOME_URL) return HOME_URL

        val lower = trimmed.lowercase(Locale.ROOT)
        if (lower.startsWith("http://") || lower.startsWith("https://")) {
            return trimmed
        }
        if (lower.startsWith("file://") || lower.startsWith("about:")) {
            return trimmed
        }

        // Check if input looks like a domain / IP / localhost URL (no spaces)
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
                return "https://$trimmed"
            }
        }

        val encoded = URLEncoder.encode(trimmed, StandardCharsets.UTF_8.name())
        return "$searchEngineBase$encoded"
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
            0xFF38BDF8L, // Cyan
            0xFF818CF8L, // Indigo
            0xFF34D399L, // Emerald
            0xFFF472B6L, // Pink
            0xFFFB923CL, // Orange
            0xFFA78BFAL, // Violet
            0xFF2DD4BFL, // Teal
            0xFFF87171L, // Coral
            0xFFFBBF24L, // Amber
            0xFF60A5FAL  // Sky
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
