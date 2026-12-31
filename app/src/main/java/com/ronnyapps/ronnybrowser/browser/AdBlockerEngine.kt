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

    fun emptyResponse(): WebResourceResponse = stealthBlockResponse("")

    /**
     * Stealth 200 OK stub responses prevent network-error detectors from tripping anti-adblock walls.
     */
    fun stealthBlockResponse(requestUrl: String): WebResourceResponse {
        val lower = requestUrl.lowercase(Locale.ROOT)
        val path = lower.substringBefore('?').substringBefore('#')
        val ext = path.substringAfterLast('.', "")
        val headers = mapOf(
            "Cache-Control" to "no-store",
            "Access-Control-Allow-Origin" to "*",
            "Access-Control-Allow-Headers" to "*"
        )

        val (mime, body) = when {
            ext == "js" || ext == "mjs" || path.contains("/gtag/js") || path.contains("/ads.js") ||
                path.contains("/ad.js") || path.contains("/prebid") || path.contains("/analytics.js") ->
                "application/javascript" to JS_STUB_BYTES
            ext == "css" ->
                "text/css" to EMPTY_BYTES
            ext == "gif" || ext == "png" || ext == "jpg" || ext == "jpeg" || ext == "webp" ||
                ext == "svg" || path.contains("/pixel") || path.contains("/beacon") || path.contains("/collect") ->
                "image/gif" to TRANSPARENT_GIF_BYTES
            ext == "xml" || path.contains("vast") || path.contains("vpaid") ->
                "application/xml" to VAST_STUB_BYTES
            ext == "json" ->
                "application/json" to JSON_STUB_BYTES
            ext == "html" || ext == "htm" ->
                "text/html" to HTML_STUB_BYTES
            else ->
                "text/plain" to EMPTY_BYTES
        }

        return WebResourceResponse(
            mime,
            "UTF-8",
            200,
            "OK",
            headers,
            ByteArrayInputStream(body)
        )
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

    companion object {
        private val EMPTY_BYTES = ByteArray(0)
        private val JS_STUB_BYTES = "/* */".toByteArray(Charsets.UTF_8)
        private val JSON_STUB_BYTES = "{}".toByteArray(Charsets.UTF_8)
        private val VAST_STUB_BYTES = "<VAST version=\"3.0\"></VAST>".toByteArray(Charsets.UTF_8)
        private val HTML_STUB_BYTES = "<!doctype html><html><body></body></html>".toByteArray(Charsets.UTF_8)
        // Minimal valid 43-byte 1x1 transparent GIF89a
        private val TRANSPARENT_GIF_BYTES = byteArrayOf(
            0x47, 0x49, 0x46, 0x38, 0x39, 0x61, 0x01, 0x00, 0x01, 0x00, 0x80.toByte(),
            0x00, 0x00, 0x00, 0x00, 0x00, 0xFF.toByte(), 0xFF.toByte(), 0xFF.toByte(),
            0x21, 0xF9.toByte(), 0x04, 0x01, 0x00, 0x00, 0x00, 0x00, 0x2C, 0x00, 0x00,
            0x00, 0x00, 0x01, 0x00, 0x01, 0x00, 0x00, 0x02, 0x02, 0x44, 0x01, 0x00, 0x3B
        )

        /**
         * Lightweight, non-breaking JS defuser that neutralizes common anti-adblock bait flags
         * and detector libraries without altering page layout or real content.
         */
        val ANTI_ADBLOCK_DEFUSER_JS = """
            (function() {
                if (window.__ronnyAdDefuser) return;
                window.__ronnyAdDefuser = true;
                try {
                    var flagValues = {
                        canRunAds: true,
                        canRunBannerAds: true,
                        isAdBlockActive: false,
                        adblockEnabled: false,
                        adBlockDetected: false,
                        __adblock__: false,
                        noAdBlock: true,
                        google_ad_status: 1,
                        adblock: false,
                        abd: false
                    };
                    Object.keys(flagValues).forEach(function(k) {
                        try {
                            Object.defineProperty(window, k, {
                                get: function() { return flagValues[k]; },
                                set: function() {},
                                configurable: true
                            });
                        } catch (e) {
                            try { window[k] = flagValues[k]; } catch (_) {}
                        }
                    });

                    function makeFabStub() {
                        var stub = {
                            setOption: function() { return stub; },
                            check: function(loop) { return false; },
                            emitEvent: function() { return stub; },
                            clearEvent: function() { return stub; },
                            on: function(detected, fn) {
                                if (!detected && typeof fn === 'function') {
                                    try { setTimeout(fn, 0); } catch (e) {}
                                }
                                return stub;
                            },
                            onDetected: function() { return stub; },
                            onNotDetected: function(fn) {
                                if (typeof fn === 'function') {
                                    try { setTimeout(fn, 0); } catch (e) {}
                                }
                                return stub;
                            }
                        };
                        return stub;
                    }

                    ['fuckAdBlock', 'blockAdBlock', 'sniffAdBlock'].forEach(function(name) {
                        if (!window[name]) {
                            try {
                                Object.defineProperty(window, name, {
                                    value: makeFabStub(),
                                    writable: false,
                                    configurable: true
                                });
                            } catch (e) {}
                        }
                    });

                    ['FuckAdBlock', 'BlockAdBlock', 'SniffAdBlock'].forEach(function(ctor) {
                        if (!window[ctor]) {
                            window[ctor] = function() { return makeFabStub(); };
                        }
                    });

                    if (!window.adsbygoogle) {
                        window.adsbygoogle = { loaded: true, push: function() { return 0; } };
                    }
                } catch (e) {}
            })();
        """.trimIndent()
    }
}
