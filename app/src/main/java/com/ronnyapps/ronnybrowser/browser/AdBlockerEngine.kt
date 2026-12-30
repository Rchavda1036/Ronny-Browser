package com.ronnyapps.ronnybrowser.browser

import android.content.Context
import android.net.Uri
import android.webkit.WebResourceResponse
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayInputStream
import java.util.Locale

class AdBlockerEngine(context: Context) {
    @Volatile
    private var blockedDomains: Set<String> = emptySet()

    private val mediaSafeExtensions = setOf(
        "mp4", "webm", "mkv", "m4v", "mov", "m3u8", "mpd", "ts", "m4s", "mp3", "m4a", "aac", "ogg", "flac", "wav"
    )

    private val adPathPatterns = listOf(
        "/pagead/", "/adserver/", "/popunder", "/popads", "/interstitial",
        "/advert.", "/ads.js", "/ad.js", "/ad_banner", "/doubleclick",
        "/vast.xml", "/vpaid", "/prebid", "/analytics.js", "/gtag/js"
    )

    init {
        loadFromAssets(context)
    }

    private fun loadFromAssets(context: Context) {
        val set = HashSet<String>(1024)
        try {
            context.assets.open("adblock_hosts.txt").bufferedReader().useLines { lines ->
                lines.forEach { line ->
                    val cleaned = line.trim().lowercase(Locale.ROOT)
                    if (cleaned.isNotEmpty() && !cleaned.startsWith("#")) {
                        set.add(cleaned)
                    }
                }
            }
        } catch (_: Exception) {
            // Keep empty fallback safely
        }
        blockedDomains = set
    }

    suspend fun reload(context: Context) = withContext(Dispatchers.IO) {
        loadFromAssets(context)
    }

    fun isSiteWhitelisted(pageUrl: String?, whitelist: Set<String>): Boolean {
        if (pageUrl.isNullOrBlank() || whitelist.isEmpty()) return false
        val host = safeHost(pageUrl) ?: return false
        return matchesDomainSet(host, whitelist)
    }

    fun shouldBlock(requestUrl: String, pageUrl: String?, isMainFrame: Boolean): Boolean {
        if (isMainFrame) return false
        val uri = try { Uri.parse(requestUrl) } catch (_: Exception) { return false }
        val scheme = uri.scheme?.lowercase(Locale.ROOT) ?: return false
        if (scheme != "http" && scheme != "https") return false

        val host = uri.host?.lowercase(Locale.ROOT)?.removePrefix("www.") ?: return false
        val pageHost = safeHost(pageUrl)

        // Never block same-origin media assets
        val path = uri.path?.lowercase(Locale.ROOT).orEmpty()
        val ext = path.substringAfterLast('.', "")
        val isMediaFile = ext in mediaSafeExtensions
        if (isMediaFile && pageHost != null && (host == pageHost || host.endsWith(".$pageHost"))) {
            return false
        }

        if (matchesDomainSet(host, blockedDomains)) {
            return true
        }

        if (!isMediaFile && adPathPatterns.any { path.contains(it) }) {
            return true
        }

        return false
    }

    fun shouldBlockPopupUrl(popupUrl: String): Boolean {
        val host = safeHost(popupUrl) ?: return false
        return matchesDomainSet(host, blockedDomains)
    }

    fun emptyResponse(): WebResourceResponse {
        return WebResourceResponse("text/plain", "UTF-8", ByteArrayInputStream(ByteArray(0)))
    }

    private fun safeHost(url: String?): String? {
        if (url.isNullOrBlank()) return null
        return try {
            Uri.parse(url).host?.lowercase(Locale.ROOT)?.removePrefix("www.")
        } catch (_: Exception) {
            null
        }
    }

    private fun matchesDomainSet(host: String, domainSet: Set<String>): Boolean {
        var current = host
        while (current.contains('.')) {
            if (current in domainSet) return true
            current = current.substringAfter('.')
        }
        return false
    }
}
