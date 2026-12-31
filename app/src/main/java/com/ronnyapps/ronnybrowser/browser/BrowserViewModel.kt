package com.ronnyapps.ronnybrowser.browser

import android.annotation.SuppressLint
import android.app.Application
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.os.Message
import android.util.Base64
import android.view.View
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.GeolocationPermissions
import android.webkit.JavascriptInterface
import android.webkit.PermissionRequest
import android.webkit.RenderProcessGoneDetail
import android.webkit.URLUtil
import android.webkit.ValueCallback
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebStorage
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.webkit.WebSettingsCompat
import androidx.webkit.WebViewFeature
import com.ronnyapps.ronnybrowser.RonnyBrowserApp
import com.ronnyapps.ronnybrowser.core.SmartUrlUtils
import com.ronnyapps.ronnybrowser.data.local.BookmarkEntity
import com.ronnyapps.ronnybrowser.data.local.TabEntity
import com.ronnyapps.ronnybrowser.data.repository.BrowserSettings
import com.ronnyapps.ronnybrowser.data.repository.OmniboxSuggestion
import com.ronnyapps.ronnybrowser.media.DetectedMedia
import com.ronnyapps.ronnybrowser.media.MediaKind
import com.ronnyapps.ronnybrowser.media.MediaSniffer
import com.ronnyapps.ronnybrowser.media.MediaSnifferScript
import com.ronnyapps.ronnybrowser.player.PlayerActivity
import com.ronnyapps.ronnybrowser.ui.components.RonnyStatusPillController
import com.ronnyapps.ronnybrowser.ui.components.StatusPillAction
import com.ronnyapps.ronnybrowser.ui.components.StatusPillTone
import com.ronnyapps.ronnybrowser.ui.icons.RonnyIcons
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

data class BrowserTabState(
    val id: String = UUID.randomUUID().toString(),
    val title: String = "New Tab",
    val url: String = SmartUrlUtils.HOME_URL,
    val isIncognito: Boolean = false,
    val isLoading: Boolean = false,
    val progress: Int = 0,
    val canGoBack: Boolean = false,
    val canGoForward: Boolean = false,
    val isDesktopMode: Boolean = false,
    val blockedCount: Int = 0,
    val detectedMedia: List<DetectedMedia> = emptyList(),
    val drmDetectedOnPage: Boolean = false,
    val vaultPromptDismissedForUrl: String = "",
    val thumbnailPath: String? = null,
    val lastAccessedAt: Long = System.currentTimeMillis()
)

data class FindInPageState(
    val active: Boolean = false,
    val query: String = "",
    val activeMatchIndex: Int = 0,
    val totalMatches: Int = 0
)

data class PendingFileChooser(
    val callback: ValueCallback<Array<Uri>>,
    val acceptTypes: Array<String>,
    val allowMultiple: Boolean
)

data class PendingWebPermission(
    val request: PermissionRequest,
    val origin: String,
    val resources: Array<String>
)

data class PendingGeolocation(
    val origin: String,
    val callback: GeolocationPermissions.Callback
)

sealed class WebLongPressTarget {
    data class Link(val url: String, val imageUrl: String? = null) : WebLongPressTarget()
    data class Image(val imageUrl: String) : WebLongPressTarget()
    data class Video(
        val srcUrl: String,
        val posterUrl: String?,
        val durationMs: Long,
        val width: Int,
        val height: Int
    ) : WebLongPressTarget()
}

class BrowserViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as RonnyBrowserApp
    val settingsRepo = app.settingsRepository
    val browserRepo = app.browserRepository
    val downloadEngine = app.downloadEngine
    val vaultStorage = app.vaultStorage
    val adBlocker = app.adBlockerEngine

    val settings: StateFlow<BrowserSettings> = settingsRepo.settingsFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, BrowserSettings())

    val bookmarks = browserRepo.bookmarks
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val speedDial = browserRepo.speedDial
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val bookmarkFolders = browserRepo.bookmarkFolders
        .stateIn(viewModelScope, SharingStarted.Eagerly, listOf("Favorites", "General", "Media"))

    val history = browserRepo.history
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val frequentlyVisited = browserRepo.frequentlyVisited
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val vaultFolders = app.database.vaultFolderDao().observeAll()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    private val _tabs = MutableStateFlow<List<BrowserTabState>>(emptyList())
    val tabs: StateFlow<List<BrowserTabState>> = _tabs.asStateFlow()

    private val _activeTabId = MutableStateFlow("")
    val activeTabId: StateFlow<String> = _activeTabId.asStateFlow()

    private val _suggestions = MutableStateFlow<List<OmniboxSuggestion>>(emptyList())
    val suggestions: StateFlow<List<OmniboxSuggestion>> = _suggestions.asStateFlow()

    // Controls smooth auto-hide of BOTH top address bar and bottom 5-button bar on scroll
    private val _barsVisible = MutableStateFlow(true)
    val barsVisible: StateFlow<Boolean> = _barsVisible.asStateFlow()

    private val _findState = MutableStateFlow(FindInPageState())
    val findState: StateFlow<FindInPageState> = _findState.asStateFlow()

    private val _fullscreenCustomView = MutableStateFlow<View?>(null)
    val fullscreenCustomView: StateFlow<View?> = _fullscreenCustomView.asStateFlow()
    private var fullscreenCallback: WebChromeClient.CustomViewCallback? = null

    // Triggered directly when the user taps the inline video controller's top-right Download button
    private val _openDownloadSheetTick = MutableStateFlow(0)
    val openDownloadSheetTick: StateFlow<Int> = _openDownloadSheetTick.asStateFlow()

    private val _pendingFileChooser = MutableStateFlow<PendingFileChooser?>(null)
    val pendingFileChooser: StateFlow<PendingFileChooser?> = _pendingFileChooser.asStateFlow()

    private val _pendingWebPermission = MutableStateFlow<PendingWebPermission?>(null)
    val pendingWebPermission: StateFlow<PendingWebPermission?> = _pendingWebPermission.asStateFlow()

    private val _pendingGeolocation = MutableStateFlow<PendingGeolocation?>(null)
    val pendingGeolocation: StateFlow<PendingGeolocation?> = _pendingGeolocation.asStateFlow()

    private val _longPressTarget = MutableStateFlow<WebLongPressTarget?>(null)
    val longPressTarget: StateFlow<WebLongPressTarget?> = _longPressTarget.asStateFlow()

    private val webViews = ConcurrentHashMap<String, WebView>()
    private val tabMediaDedup = ConcurrentHashMap<String, MutableSet<String>>()
    private val lastSafeSearchRewrite = ConcurrentHashMap<String, String>()
    private val incognitoVisitedHosts = ConcurrentHashMap.newKeySet<String>()
    private val blobChunks = ConcurrentHashMap<String, StringBuilder>()
    private val mainHandler = Handler(Looper.getMainLooper())
    private var defaultMobileUa: String = ""

    private val desktopUserAgent =
        "Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36"

    init {
        PlayerActivity.onPositionSync = { _, pageUrl, posMs ->
            mainHandler.post {
                val active = getActiveTab()
                if (active != null && (pageUrl.isBlank() || active.url == pageUrl || SmartUrlUtils.extractHost(active.url) == SmartUrlUtils.extractHost(pageUrl))) {
                    seekToMsFullscreenWebVideo(posMs)
                    resetActiveWebViewViewport()
                }
            }
        }

        viewModelScope.launch(Dispatchers.IO) {
            val saved = browserRepo.loadSavedTabs()
            if (saved.isNotEmpty()) {
                val restored = saved.map {
                    BrowserTabState(
                        id = it.id,
                        title = it.title.ifBlank { "New Tab" },
                        url = it.url.ifBlank { SmartUrlUtils.HOME_URL },
                        isIncognito = false,
                        thumbnailPath = it.thumbnailPath,
                        lastAccessedAt = it.lastAccessedAt
                    )
                }
                _tabs.value = restored
                _activeTabId.value = saved.firstOrNull { it.isActive }?.id ?: restored.first().id
            } else {
                val firstTab = BrowserTabState(title = "New Tab", url = SmartUrlUtils.HOME_URL)
                _tabs.value = listOf(firstTab)
                _activeTabId.value = firstTab.id
            }
        }

        viewModelScope.launch {
            settings.collect { current ->
                applyForceDarkToAllWebViews(current)
            }
        }
    }

    fun getActiveTab(): BrowserTabState? {
        return _tabs.value.firstOrNull { it.id == _activeTabId.value } ?: _tabs.value.firstOrNull()
    }

    fun getOrCreateWebView(tabId: String): WebView {
        webViews[tabId]?.let { return it }
        val tab = _tabs.value.firstOrNull { it.id == tabId } ?: BrowserTabState(id = tabId)
        val wv = createConfiguredWebView(tab)
        webViews[tabId] = wv
        if (!SmartUrlUtils.isHomeUrl(tab.url)) {
            val safeUrl = maybeRewriteGoogleSafeSearch(tabId, tab.url) ?: tab.url
            wv.loadUrl(safeUrl)
        }
        return wv
    }

    @SuppressLint("SetJavaScriptEnabled")
    @Suppress("DEPRECATION")
    private fun createConfiguredWebView(tab: BrowserTabState): WebView {
        val wv = WebView(app).apply {
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
            // Removed forced LAYER_TYPE_HARDWARE to save GPU RAM across multiple tabs
            isFocusable = true
            isFocusableInTouchMode = true

            if (defaultMobileUa.isEmpty()) {
                defaultMobileUa = settings.userAgentString
            }

            settings.apply {
                javaScriptEnabled = true
                domStorageEnabled = !tab.isIncognito
                databaseEnabled = !tab.isIncognito
                mediaPlaybackRequiresUserGesture = false
                allowFileAccess = false
                allowContentAccess = true
                useWideViewPort = true
                loadWithOverviewMode = true
                setSupportZoom(true)
                builtInZoomControls = true
                displayZoomControls = false
                setSupportMultipleWindows(true)
                javaScriptCanOpenWindowsAutomatically = false
                mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
                cacheMode = if (tab.isIncognito) WebSettings.LOAD_NO_CACHE else WebSettings.LOAD_DEFAULT
                saveFormData = !tab.isIncognito
                userAgentString = if (tab.isDesktopMode) desktopUserAgent else defaultMobileUa
            }

            val cookieManager = CookieManager.getInstance()
            cookieManager.setAcceptCookie(true)
            cookieManager.setAcceptThirdPartyCookies(this, !tab.isIncognito)

            applyForceDarkToWebView(this, this@BrowserViewModel.settings.value)
            addJavascriptInterface(MediaJsBridge(tab.id), "RonnyMediaBridge")

            setDownloadListener { url, userAgent, contentDisposition, mimetype, contentLength ->
                handleWebDownloadListener(
                    tabId = tab.id,
                    pageUrl = this.url.orEmpty().ifBlank { _tabs.value.firstOrNull { it.id == tab.id }?.url.orEmpty() },
                    webView = this,
                    url = url.orEmpty(),
                    userAgent = userAgent.orEmpty(),
                    contentDisposition = contentDisposition.orEmpty(),
                    mimeType = mimetype.orEmpty(),
                    contentLength = contentLength
                )
            }

            setFindListener { activeMatchOrdinal, numberOfMatches, _ ->
                if (_activeTabId.value == tab.id) {
                    _findState.update {
                        it.copy(
                            activeMatchIndex = if (numberOfMatches > 0) activeMatchOrdinal + 1 else 0,
                            totalMatches = numberOfMatches
                        )
                    }
                }
            }

            setOnScrollChangeListener { _, _, scrollY, _, oldScrollY ->
                if (_activeTabId.value != tab.id) return@setOnScrollChangeListener
                if (!this@BrowserViewModel.settings.value.bottomBarAutoHide) {
                    _barsVisible.value = true
                    return@setOnScrollChangeListener
                }
                val dy = scrollY - oldScrollY
                if (scrollY < 48 || dy < -16) {
                    _barsVisible.value = true
                } else if (dy > 26 && scrollY > 110) {
                    _barsVisible.value = false
                }
            }

            webViewClient = createWebViewClient(tab.id, tab.isIncognito)
            webChromeClient = createWebChromeClient(tab.id)
        }
        return wv
    }

    private fun handleWebDownloadListener(
        tabId: String,
        pageUrl: String,
        webView: WebView,
        url: String,
        userAgent: String,
        contentDisposition: String,
        mimeType: String,
        contentLength: Long
    ) {
        if (url.isBlank()) return
        val guessedFile = URLUtil.guessFileName(
            url,
            contentDisposition.ifBlank { null },
            mimeType.ifBlank { null }
        ).ifBlank { "download.bin" }
        val ext = guessedFile.substringAfterLast('.', "").lowercase()
        val baseTitle = guessedFile.substringBeforeLast('.', guessedFile).ifBlank { "Download" }
        val cleanMime = mimeType.ifBlank { "application/octet-stream" }

        if (url.startsWith("blob:", ignoreCase = true) || url.startsWith("data:", ignoreCase = true)) {
            val reqId = UUID.randomUUID().toString()
            blobChunks[reqId] = StringBuilder()
            webView.evaluateJavascript(
                MediaSnifferScript.blobToBase64BridgeJs(reqId, url, guessedFile, cleanMime),
                null
            )
            RonnyStatusPillController.show(
                message = "Saving $guessedFile to Vault...",
                icon = RonnyIcons.Download,
                tone = StatusPillTone.ACCENT
            )
            return
        }

        val tabSnapshot = _tabs.value.firstOrNull { it.id == tabId }
        val ua = userAgent.ifBlank {
            if (tabSnapshot?.isDesktopMode == true) desktopUserAgent else defaultMobileUa
        }
        val cookie = runCatching { CookieManager.getInstance().getCookie(url) }.getOrNull().orEmpty()
        val headers = linkedMapOf<String, String>()
        if (ua.isNotBlank()) headers["User-Agent"] = ua
        if (pageUrl.startsWith("http")) headers["Referer"] = pageUrl
        if (cookie.isNotBlank()) headers["Cookie"] = cookie

        val media = DetectedMedia(
            url = url,
            pageUrl = pageUrl,
            title = baseTitle,
            kind = when {
                ext == "m3u8" -> MediaKind.HLS
                ext == "mpd" -> MediaKind.DASH
                cleanMime.startsWith("audio/") -> MediaKind.AUDIO_DIRECT
                else -> MediaKind.VIDEO_DIRECT
            },
            mimeType = cleanMime,
            extension = ext.ifBlank { "bin" },
            contentLengthBytes = contentLength.coerceAtLeast(0L),
            headers = headers
        )
        downloadEngine.enqueue(
            media = media,
            overrideUrl = url,
            customTitle = baseTitle,
            qualityLabel = if (cleanMime.startsWith("video/") || cleanMime.startsWith("audio/")) "" else ext.uppercase(),
            estimatedSizeBytes = contentLength.coerceAtLeast(0L)
        )
        val curSettings = settings.value
        RonnyStatusPillController.show(
            message = if (curSettings.multiThreadedDownloadingEnabled) {
                "Downloading $guessedFile • ${curSettings.downloadThreadCount} Threads"
            } else {
                "Downloading $guessedFile"
            },
            icon = RonnyIcons.Download,
            tone = StatusPillTone.ACCENT
        )
    }

    fun startDirectUrlDownload(url: String, suggestedName: String = "", mimeHint: String = "") {
        val active = getActiveTab()
        val pageUrl = active?.url.orEmpty()
        val guessed = suggestedName.ifBlank {
            URLUtil.guessFileName(url, null, mimeHint.ifBlank { null }).ifBlank { "download" }
        }
        val ext = guessed.substringAfterLast('.', "").lowercase()
        val title = guessed.substringBeforeLast('.', guessed).ifBlank { "Download" }
        val ua = if (active?.isDesktopMode == true) desktopUserAgent else defaultMobileUa
        val headers = MediaSniffer.captureHeaders(url, pageUrl, emptyMap(), ua)
        val cleanMime = mimeHint.ifBlank {
            when (ext) {
                "jpg", "jpeg" -> "image/jpeg"
                "png" -> "image/png"
                "webp" -> "image/webp"
                "gif" -> "image/gif"
                "mp4" -> "video/mp4"
                "mp3" -> "audio/mpeg"
                "pdf" -> "application/pdf"
                else -> "application/octet-stream"
            }
        }
        downloadEngine.enqueue(
            media = DetectedMedia(
                url = url,
                pageUrl = pageUrl,
                title = title,
                kind = if (ext == "m3u8") MediaKind.HLS else if (cleanMime.startsWith("audio/")) MediaKind.AUDIO_DIRECT else MediaKind.VIDEO_DIRECT,
                mimeType = cleanMime,
                extension = ext.ifBlank { "bin" },
                headers = headers
            ),
            overrideUrl = url,
            customTitle = title,
            qualityLabel = ext.uppercase()
        )
        RonnyStatusPillController.show(
            message = "Saving $guessed to Vault",
            icon = RonnyIcons.Download,
            tone = StatusPillTone.ACCENT
        )
    }

    private fun maybeRewriteGoogleSafeSearch(tabId: String, url: String): String? {
        if (!settings.value.keepGoogleSafeSearchOff) return null
        val rewritten = SmartUrlUtils.rewriteGoogleSafeSearchOff(url) ?: return null
        // Loop guard: never rewrite the exact same target URL twice in a row
        if (lastSafeSearchRewrite[tabId] == rewritten) return null
        lastSafeSearchRewrite[tabId] = rewritten
        return rewritten
    }

    private fun createWebViewClient(tabId: String, isIncognito: Boolean): WebViewClient {
        return object : WebViewClient() {
            override fun shouldInterceptRequest(
                view: WebView?,
                request: WebResourceRequest?
            ): WebResourceResponse? {
                val reqUrl = request?.url?.toString() ?: return null
                val tabSnapshot = _tabs.value.firstOrNull { it.id == tabId }
                val pageUrl = tabSnapshot?.url.orEmpty()
                val curSettings = this@BrowserViewModel.settings.value

                if (curSettings.adBlockEnabled &&
                    !adBlocker.isSiteWhitelisted(pageUrl, curSettings.adBlockWhitelistedHosts) &&
                    adBlocker.shouldBlock(reqUrl, pageUrl, request.isForMainFrame)
                ) {
                    mainHandler.post {
                        updateTab(tabId) { it.copy(blockedCount = it.blockedCount + 1) }
                    }
                    return adBlocker.stealthBlockResponse(reqUrl)
                }

                if (!request.isForMainFrame) {
                    val mimeHint = request.requestHeaders["Accept"]
                    val ua = if (tabSnapshot?.isDesktopMode == true) desktopUserAgent else defaultMobileUa
                    val candidate = MediaSniffer.buildCandidate(
                        url = reqUrl,
                        pageUrl = pageUrl,
                        pageTitle = tabSnapshot?.title.orEmpty(),
                        requestHeaders = request.requestHeaders ?: emptyMap(),
                        userAgent = ua,
                        mimeHint = if (mimeHint?.startsWith("video/") == true || mimeHint?.startsWith("audio/") == true) mimeHint else null
                    )
                    if (candidate != null) {
                        recordDetectedMedia(tabId, candidate)
                    }
                }
                return super.shouldInterceptRequest(view, request)
            }

            override fun shouldOverrideUrlLoading(
                view: WebView?,
                request: WebResourceRequest?
            ): Boolean {
                val uri = request?.url ?: return false
                val url = uri.toString()
                val scheme = uri.scheme?.lowercase().orEmpty()

                if (scheme == "http" || scheme == "https") {
                    val curSettings = this@BrowserViewModel.settings.value
                    val tabSnapshot = _tabs.value.firstOrNull { it.id == tabId }

                    if (request.isForMainFrame) {
                        val rewritten = maybeRewriteGoogleSafeSearch(tabId, url)
                        if (rewritten != null) {
                            view?.loadUrl(rewritten)
                            return true
                        }
                    }

                    if (curSettings.adBlockEnabled &&
                        !request.isForMainFrame &&
                        !adBlocker.isSiteWhitelisted(tabSnapshot?.url, curSettings.adBlockWhitelistedHosts) &&
                        adBlocker.shouldBlockPopupUrl(url)
                    ) {
                        updateTab(tabId) { it.copy(blockedCount = it.blockedCount + 1) }
                        return true
                    }

                    if (curSettings.autoOpenNativePlayer && request.hasGesture()) {
                        val classified = MediaSniffer.classifyUrl(url)
                        if (classified != null && classified.first != MediaKind.AUDIO_DIRECT) {
                            val ua = if (tabSnapshot?.isDesktopMode == true) desktopUserAgent else defaultMobileUa
                            val headers = MediaSniffer.captureHeaders(url, tabSnapshot?.url.orEmpty(), emptyMap(), ua)
                            PlayerActivity.launch(
                                context = app,
                                url = url,
                                title = tabSnapshot?.title.orEmpty().ifBlank { "Video" },
                                headers = headers,
                                pageUrl = tabSnapshot?.url.orEmpty(),
                                isHls = classified.first == MediaKind.HLS
                            )
                            return true
                        }
                    }
                    return false
                }

                if (scheme == "intent" || scheme == "mailto" || scheme == "tel") {
                    runCatching {
                        val intent = if (scheme == "intent") {
                            Intent.parseUri(url, Intent.URI_INTENT_SCHEME)
                        } else {
                            Intent(Intent.ACTION_VIEW, uri)
                        }
                        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        app.startActivity(intent)
                    }
                    return true
                }
                return true
            }

            override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                val safeUrl = url.orEmpty()
                // Fallback rewrite if navigation entered Google Search without shouldOverrideUrlLoading
                val rewritten = maybeRewriteGoogleSafeSearch(tabId, safeUrl)
                if (rewritten != null) {
                    view?.stopLoading()
                    view?.loadUrl(rewritten)
                    return
                }
                if (isIncognito && safeUrl.startsWith("http")) {
                    val host = SmartUrlUtils.extractHost(safeUrl)
                    if (host.isNotBlank()) incognitoVisitedHosts.add(host)
                }
                tabMediaDedup[tabId]?.clear()
                // Immediately invalidate stale preview thumbnail when navigating to a new page
                val oldThumb = _tabs.value.firstOrNull { it.id == tabId }?.thumbnailPath
                if (oldThumb != null) {
                    viewModelScope.launch(Dispatchers.IO) { runCatching { File(oldThumb).delete() } }
                }
                updateTab(tabId) {
                    it.copy(
                        url = safeUrl.ifBlank { it.url },
                        isLoading = true,
                        progress = 10,
                        blockedCount = 0,
                        detectedMedia = emptyList(),
                        drmDetectedOnPage = false,
                        vaultPromptDismissedForUrl = "",
                        thumbnailPath = null,
                        canGoBack = view?.canGoBack() ?: false,
                        canGoForward = view?.canGoForward() ?: false
                    )
                }
                _barsVisible.value = true
                val curSettings = this@BrowserViewModel.settings.value
                if (curSettings.adBlockEnabled && !adBlocker.isSiteWhitelisted(safeUrl, curSettings.adBlockWhitelistedHosts)) {
                    view?.evaluateJavascript(AdBlockerEngine.ANTI_ADBLOCK_DEFUSER_JS, null)
                }
                if (SmartUrlUtils.isGoogleSearchUrl(safeUrl)) {
                    view?.evaluateJavascript(MediaSnifferScript.HIDE_GOOGLE_SAFESEARCH_BANNER_JS, null)
                }
            }

            override fun onPageFinished(view: WebView?, url: String?) {
                val safeUrl = url.orEmpty()
                if (safeUrl.contains("safe=off", ignoreCase = true)) {
                    lastSafeSearchRewrite.remove(tabId)
                }
                val title = view?.title.orEmpty().ifBlank { SmartUrlUtils.extractDisplayUrl(safeUrl) }
                updateTab(tabId) {
                    it.copy(
                        url = safeUrl.ifBlank { it.url },
                        title = title.ifBlank { it.title },
                        isLoading = false,
                        progress = 100,
                        canGoBack = view?.canGoBack() ?: false,
                        canGoForward = view?.canGoForward() ?: false
                    )
                }
                val curSettings = this@BrowserViewModel.settings.value
                if (curSettings.adBlockEnabled && !adBlocker.isSiteWhitelisted(safeUrl, curSettings.adBlockWhitelistedHosts)) {
                    view?.evaluateJavascript(AdBlockerEngine.ANTI_ADBLOCK_DEFUSER_JS, null)
                }
                // Run media sniffer ONCE on page finished (no longer spammed on 40..95% progress ticks)
                view?.evaluateJavascript(MediaSnifferScript.SNIFFER_JS, null)
                if (SmartUrlUtils.isGoogleSearchUrl(safeUrl)) {
                    view?.evaluateJavascript(MediaSnifferScript.HIDE_GOOGLE_SAFESEARCH_BANNER_JS, null)
                }
                view?.let {
                    applyForceDarkToWebView(it, curSettings, safeUrl)
                    applyForceDarkCssIfNeeded(it, curSettings, safeUrl)
                }

                if (!isIncognito && safeUrl.startsWith("http")) {
                    viewModelScope.launch(Dispatchers.IO) {
                        browserRepo.recordHistory(title, safeUrl)
                        persistTabsAsync()
                    }
                }
                // Capture fresh versioned preview after 300ms render settle
                if (!isIncognito && view != null && !SmartUrlUtils.isHomeUrl(safeUrl)) {
                    mainHandler.postDelayed({
                        if (webViews[tabId] === view) {
                            captureTabThumbnail(tabId, view)
                        }
                    }, 300L)
                }
                // Suspend inactive background tabs once page finishes loading to save CPU & RAM
                if (_activeTabId.value != tabId && view != null) {
                    runCatching { view.onPause() }
                }
            }

            override fun onRenderProcessGone(view: WebView?, detail: RenderProcessGoneDetail?): Boolean {
                val tabUrl = _tabs.value.firstOrNull { it.id == tabId }?.url.orEmpty()
                destroyWebView(tabId)
                if (!SmartUrlUtils.isHomeUrl(tabUrl) && _tabs.value.any { it.id == tabId }) {
                    val fresh = getOrCreateWebView(tabId)
                    fresh.loadUrl(tabUrl)
                    if (_activeTabId.value == tabId) {
                        RonnyStatusPillController.show(
                            message = "Page reloaded after crash",
                            icon = RonnyIcons.RotateCw,
                            tone = StatusPillTone.ERROR
                        )
                    }
                }
                return true
            }
        }
    }

    private fun createWebChromeClient(tabId: String): WebChromeClient {
        return object : WebChromeClient() {
            override fun onProgressChanged(view: WebView?, newProgress: Int) {
                updateTab(tabId) {
                    it.copy(
                        progress = newProgress,
                        isLoading = newProgress < 100,
                        canGoBack = view?.canGoBack() ?: false,
                        canGoForward = view?.canGoForward() ?: false
                    )
                }
            }

            override fun onReceivedTitle(view: WebView?, title: String?) {
                if (!title.isNullOrBlank()) {
                    updateTab(tabId) { it.copy(title = title) }
                }
            }

            override fun onCreateWindow(
                view: WebView?,
                isDialog: Boolean,
                isUserGesture: Boolean,
                resultMsg: Message?
            ): Boolean {
                val curSettings = this@BrowserViewModel.settings.value
                val tab = _tabs.value.firstOrNull { it.id == tabId }
                val pageUrl = tab?.url.orEmpty()
                val pageHost = SmartUrlUtils.extractHost(pageUrl)
                val popupsAllowedHere = !curSettings.blockPopupsEnabled ||
                    adBlocker.isSiteWhitelisted(pageUrl, curSettings.popupAllowedHosts)

                val transport = resultMsg?.obj as? WebView.WebViewTransport ?: return false

                if (!popupsAllowedHere) {
                    // Use a lightweight throwaway probe WebView to capture the popup target URL for "Open once"
                    val probe = WebView(app)
                    var handled = false
                    val cleanup = Runnable {
                        if (!handled) {
                            handled = true
                            runCatching { probe.stopLoading(); probe.destroy() }
                        }
                    }
                    mainHandler.postDelayed(cleanup, 3000L)

                    fun handleCapturedPopup(popupUrl: String) {
                        if (handled) return
                        handled = true
                        mainHandler.removeCallbacks(cleanup)
                        runCatching { probe.stopLoading(); probe.destroy() }

                        val isAdPopup = adBlocker.shouldBlockPopupUrl(popupUrl)
                        if (!isUserGesture || isAdPopup) {
                            updateTab(tabId) { it.copy(blockedCount = it.blockedCount + 1) }
                            val actions = buildList {
                                if (popupUrl.startsWith("http")) {
                                    add(StatusPillAction("Open once") {
                                        openNewTab(url = popupUrl, isIncognito = tab?.isIncognito ?: false, switchToIt = true)
                                    })
                                }
                                if (pageHost.isNotBlank()) {
                                    add(StatusPillAction("Allow site", accent = false) {
                                        viewModelScope.launch {
                                            settingsRepo.allowPopupHost(pageHost)
                                            if (popupUrl.startsWith("http")) {
                                                openNewTab(url = popupUrl, isIncognito = tab?.isIncognito ?: false, switchToIt = true)
                                            }
                                        }
                                    })
                                }
                            }
                            RonnyStatusPillController.show(
                                message = "Pop-up blocked",
                                icon = RonnyIcons.ShieldOff,
                                tone = StatusPillTone.ERROR,
                                durationMs = 5000L,
                                actions = actions
                            )
                        } else if (popupUrl.startsWith("http")) {
                            openNewTab(url = popupUrl, isIncognito = tab?.isIncognito ?: false, switchToIt = true)
                        }
                    }

                    probe.webViewClient = object : WebViewClient() {
                        override fun shouldOverrideUrlLoading(v: WebView?, r: WebResourceRequest?): Boolean {
                            val u = r?.url?.toString().orEmpty()
                            if (u.isNotBlank()) handleCapturedPopup(u)
                            return true
                        }

                        override fun onPageStarted(v: WebView?, u: String?, favicon: Bitmap?) {
                            if (!u.isNullOrBlank()) handleCapturedPopup(u)
                        }
                    }
                    transport.webView = probe
                    resultMsg.sendToTarget()
                    return true
                }

                val newTab = openNewTab(
                    url = SmartUrlUtils.HOME_URL,
                    isIncognito = tab?.isIncognito ?: false,
                    switchToIt = isUserGesture
                )
                val targetWebView = getOrCreateWebView(newTab.id)
                transport.webView = targetWebView
                resultMsg.sendToTarget()
                return true
            }

            override fun onShowCustomView(view: View?, callback: CustomViewCallback?) {
                if (view == null) return
                val tab = _tabs.value.firstOrNull { it.id == tabId }
                val isBlocked = MediaSniffer.isDownloadBlockedUrl(tab?.url)
                val sniffed = if (!isBlocked) {
                    tab?.detectedMedia?.firstOrNull { !it.isDrmProtected && (it.kind == MediaKind.HLS || it.kind == MediaKind.VIDEO_DIRECT) }
                } else null

                if (sniffed != null && tab != null) {
                    val wv = webViews[tabId]
                    val launchAt = { currentMs: Long ->
                        callback?.onCustomViewHidden()
                        PlayerActivity.launch(
                            context = app,
                            url = sniffed.url,
                            title = tab.title.ifBlank { sniffed.title },
                            headers = sniffed.headers,
                            pageUrl = tab.url,
                            isHls = sniffed.kind == MediaKind.HLS,
                            startPositionMs = currentMs
                        )
                    }
                    if (wv != null) {
                        wv.evaluateJavascript(MediaSnifferScript.PAUSE_AND_GET_VIDEO_INFO_JS) { raw ->
                            val posMs = raw?.trim('"')?.substringBefore('|')?.toLongOrNull() ?: 0L
                            launchAt(posMs)
                        }
                    } else {
                        launchAt(0L)
                    }
                    return
                }

                // Fallback for MSE-only / DRM / blocklisted streams: suppress site controls & show unified HUD
                fullscreenCallback?.onCustomViewHidden()
                fullscreenCallback = callback
                _fullscreenCustomView.value = view
                webViews[_activeTabId.value]?.evaluateJavascript(
                    MediaSnifferScript.setFullscreenControlsSuppressedJs(true),
                    null
                )
            }

            override fun onHideCustomView() {
                webViews[_activeTabId.value]?.evaluateJavascript(
                    MediaSnifferScript.setFullscreenControlsSuppressedJs(false),
                    null
                )
                _fullscreenCustomView.value = null
                fullscreenCallback?.onCustomViewHidden()
                fullscreenCallback = null
                resetActiveWebViewViewport()
            }

            override fun onShowFileChooser(
                webView: WebView?,
                filePathCallback: ValueCallback<Array<Uri>>?,
                fileChooserParams: FileChooserParams?
            ): Boolean {
                val cb = filePathCallback ?: return false
                _pendingFileChooser.value?.callback?.onReceiveValue(null)
                val types = fileChooserParams?.acceptTypes?.filter { it.isNotBlank() }?.toTypedArray() ?: arrayOf("*/*")
                val allowMultiple = fileChooserParams?.mode == FileChooserParams.MODE_OPEN_MULTIPLE
                _pendingFileChooser.value = PendingFileChooser(
                    callback = cb,
                    acceptTypes = if (types.isEmpty()) arrayOf("*/*") else types,
                    allowMultiple = allowMultiple
                )
                return true
            }

            override fun onPermissionRequest(request: PermissionRequest?) {
                val req = request ?: return
                val origin = req.origin?.toString().orEmpty()
                val res = req.resources ?: emptyArray()
                if (res.isEmpty()) {
                    req.deny()
                    return
                }
                mainHandler.post {
                    _pendingWebPermission.value = PendingWebPermission(req, origin, res)
                }
            }

            override fun onGeolocationPermissionsShowPrompt(
                origin: String?,
                callback: GeolocationPermissions.Callback?
            ) {
                if (origin.isNullOrBlank() || callback == null) {
                    callback?.invoke(origin.orEmpty(), false, false)
                    return
                }
                mainHandler.post {
                    _pendingGeolocation.value = PendingGeolocation(origin, callback)
                }
            }
        }
    }

    fun resolvePendingFileChooser(uris: Array<Uri>?) {
        val req = _pendingFileChooser.value ?: return
        _pendingFileChooser.value = null
        req.callback.onReceiveValue(uris)
    }

    fun resolvePendingWebPermission(grant: Boolean) {
        val req = _pendingWebPermission.value ?: return
        _pendingWebPermission.value = null
        runCatching {
            if (grant) req.request.grant(req.resources) else req.request.deny()
        }
    }

    fun resolvePendingGeolocation(grant: Boolean) {
        val req = _pendingGeolocation.value ?: return
        _pendingGeolocation.value = null
        runCatching {
            req.callback.invoke(req.origin, grant, false)
        }
    }

    fun clearLongPressTarget() {
        _longPressTarget.value = null
    }

    fun onWebViewLongPress(tabId: String, wv: WebView, touchX: Float, touchY: Float): Boolean {
        val hit = wv.hitTestResult ?: return false
        when (hit.type) {
            WebView.HitTestResult.SRC_ANCHOR_TYPE,
            WebView.HitTestResult.SRC_IMAGE_ANCHOR_TYPE -> {
                val imgUrl = if (hit.type == WebView.HitTestResult.SRC_IMAGE_ANCHOR_TYPE) hit.extra else null
                val msg = mainHandler.obtainMessage()
                msg.target = Handler(Looper.getMainLooper()) { m ->
                    val href = m.data?.getString("url").orEmpty().ifBlank { hit.extra.orEmpty() }
                    if (href.startsWith("http")) {
                        _longPressTarget.value = WebLongPressTarget.Link(href, imgUrl)
                    } else if (!imgUrl.isNullOrBlank() && imgUrl.startsWith("http")) {
                        _longPressTarget.value = WebLongPressTarget.Image(imgUrl)
                    }
                    true
                }
                wv.requestFocusNodeHref(msg)
                return true
            }
            WebView.HitTestResult.IMAGE_TYPE -> {
                val img = hit.extra.orEmpty()
                if (img.startsWith("http") || img.startsWith("data:")) {
                    _longPressTarget.value = WebLongPressTarget.Image(img)
                    return true
                }
            }
            else -> {
                val tab = _tabs.value.firstOrNull { it.id == tabId }
                if (!MediaSniffer.isDownloadBlockedUrl(tab?.url) && tab?.drmDetectedOnPage != true) {
                    val density = app.resources.displayMetrics.density.coerceAtLeast(1f)
                    val cssX = touchX / density
                    val cssY = touchY / density
                    wv.evaluateJavascript(MediaSnifferScript.hitTestElementJs(cssX, cssY)) { raw ->
                        val cleaned = raw?.takeIf { it != "null" && it != "\"\"" }?.let {
                            if (it.startsWith("\"") && it.endsWith("\"")) {
                                runCatching { JSONObject("{\"v\":$it}").getString("v") }.getOrDefault("")
                            } else it
                        }.orEmpty()
                        if (cleaned.startsWith("{")) {
                            runCatching {
                                val obj = JSONObject(cleaned)
                                if (obj.optString("type") == "video") {
                                    _longPressTarget.value = WebLongPressTarget.Video(
                                        srcUrl = obj.optString("url"),
                                        posterUrl = obj.optString("poster").takeIf { it.isNotBlank() },
                                        durationMs = obj.optLong("durationMs", 0L),
                                        width = obj.optInt("width", 0),
                                        height = obj.optInt("height", 0)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
        return false
    }

    fun openInBackgroundTab(url: String) {
        val active = getActiveTab()
        openNewTab(url = url, isIncognito = active?.isIncognito ?: false, switchToIt = false)
        RonnyStatusPillController.show(
            message = "Opened in background tab",
            icon = RonnyIcons.Plus,
            tone = StatusPillTone.ACCENT
        )
    }

    private inner class MediaJsBridge(private val tabId: String) {
        @JavascriptInterface
        fun onMediaFound(payloadJson: String) {
            handleMediaPayload(tabId, payloadJson, openSheetAfter = false)
        }

        @JavascriptInterface
        fun onRequestDownload(payloadJson: String) {
            val tabSnapshot = _tabs.value.firstOrNull { it.id == tabId }
            if (MediaSniffer.isDownloadBlockedUrl(tabSnapshot?.url)) return
            handleMediaPayload(tabId, payloadJson, openSheetAfter = true)
            mainHandler.post {
                if (_activeTabId.value == tabId && !MediaSniffer.isDownloadBlockedUrl(getActiveTab()?.url)) {
                    _openDownloadSheetTick.value += 1
                }
            }
        }

        @JavascriptInterface
        fun onDrmDetected(keySystem: String) {
            mainHandler.post {
                updateTab(tabId) { it.copy(drmDetectedOnPage = true) }
            }
        }

        @JavascriptInterface
        fun onBlobChunk(reqId: String, fileName: String, mimeType: String, chunk: String, isLast: Boolean) {
            val buf = blobChunks.getOrPut(reqId) { StringBuilder() }
            buf.append(chunk)
            if (isLast) {
                val b64 = blobChunks.remove(reqId)?.toString().orEmpty()
                val pageUrl = _tabs.value.firstOrNull { it.id == tabId }?.url.orEmpty()
                runCatching {
                    val bytes = Base64.decode(b64, Base64.DEFAULT)
                    downloadEngine.saveBytesToVault(fileName, mimeType, bytes, pageUrl, "blob://$fileName")
                }.onFailure {
                    mainHandler.post {
                        RonnyStatusPillController.show(
                            message = "Blob download failed",
                            icon = RonnyIcons.Close,
                            tone = StatusPillTone.ERROR
                        )
                    }
                }
            }
        }

        @JavascriptInterface
        fun onBlobError(reqId: String, reason: String) {
            blobChunks.remove(reqId)
            mainHandler.post {
                RonnyStatusPillController.show(
                    message = reason.ifBlank { "Blob download failed" },
                    icon = RonnyIcons.Close,
                    tone = StatusPillTone.ERROR
                )
            }
        }
    }

    private fun handleMediaPayload(tabId: String, payloadJson: String, openSheetAfter: Boolean) {
        try {
            val obj = JSONObject(payloadJson)
            val url = obj.optString("url")
            if (url.isNotBlank()) {
                val kindHint = obj.optString("kind", "video")
                val pageTitle = obj.optString("title")
                val poster = obj.optString("poster").takeIf { it.isNotBlank() }
                val durMs = obj.optLong("durationMs", 0L)
                val width = obj.optInt("width", 0)
                val height = obj.optInt("height", 0)
                val drm = obj.optBoolean("drm", false)

                val tabSnapshot = _tabs.value.firstOrNull { it.id == tabId } ?: return
                if (MediaSniffer.isDownloadBlockedUrl(tabSnapshot.url)) return
                val ua = if (tabSnapshot.isDesktopMode) desktopUserAgent else defaultMobileUa
                val mimeHint = if (kindHint == "audio") "audio/mpeg" else "video/mp4"
                val candidate = MediaSniffer.buildCandidate(
                    url = url,
                    pageUrl = tabSnapshot.url,
                    pageTitle = pageTitle.ifBlank { tabSnapshot.title },
                    requestHeaders = emptyMap(),
                    userAgent = ua,
                    mimeHint = mimeHint,
                    posterUrl = poster,
                    durationMs = durMs,
                    width = width,
                    height = height,
                    isDrm = drm
                )
                if (candidate != null) {
                    recordDetectedMedia(tabId, candidate)
                }
            }
        } catch (_: Exception) {
            // Ignore malformed JS payloads gracefully
        }
        if (openSheetAfter) {
            // Still opens the sheet even if the stream was captured via network layer (e.g. blob MSE backed by .m3u8)
        }
    }

    private fun recordDetectedMedia(tabId: String, candidate: DetectedMedia) {
        val seen = tabMediaDedup.getOrPut(tabId) { ConcurrentHashMap.newKeySet() }
        val key = MediaSniffer.canonicalKey(candidate.url)
        if (!seen.add(key)) return

        mainHandler.post {
            updateTab(tabId) { tab ->
                if (MediaSniffer.isDownloadBlockedUrl(tab.url)) return@updateTab tab
                val merged = (tab.detectedMedia + candidate).distinctBy { MediaSniffer.canonicalKey(it.url) }
                val sorted = merged.sortedWith(
                    compareByDescending<DetectedMedia> { it.kind == MediaKind.HLS }
                        .thenByDescending { it.height }
                        .thenByDescending { it.detectedAt }
                )
                tab.copy(detectedMedia = sorted.take(20))
            }
        }
    }

    fun dismissVaultPromptForCurrentPage() {
        val tab = getActiveTab() ?: return
        updateTab(tab.id) { it.copy(vaultPromptDismissedForUrl = it.url) }
    }

    fun ensureDetectedMediaForVideo(target: WebLongPressTarget.Video) {
        val tab = getActiveTab() ?: return
        if (MediaSniffer.isDownloadBlockedUrl(tab.url) || tab.drmDetectedOnPage) return
        if (target.srcUrl.startsWith("http")) {
            val ua = if (tab.isDesktopMode) desktopUserAgent else defaultMobileUa
            val candidate = MediaSniffer.buildCandidate(
                url = target.srcUrl,
                pageUrl = tab.url,
                pageTitle = tab.title,
                requestHeaders = emptyMap(),
                userAgent = ua,
                mimeHint = "video/mp4",
                posterUrl = target.posterUrl,
                durationMs = target.durationMs,
                width = target.width,
                height = target.height,
                isDrm = false
            )
            if (candidate != null) {
                recordDetectedMedia(tab.id, candidate)
            }
        }
    }

    fun seekFullscreenWebVideo(deltaSeconds: Int) {
        webViews[_activeTabId.value]?.evaluateJavascript(MediaSnifferScript.seekActiveVideoJs(deltaSeconds), null)
    }

    fun seekToMsFullscreenWebVideo(targetMs: Long) {
        webViews[_activeTabId.value]?.evaluateJavascript(MediaSnifferScript.seekToMsActiveVideoJs(targetMs), null)
    }

    fun togglePlayPauseFullscreenWebVideo(onState: ((isPlaying: Boolean) -> Unit)? = null) {
        val wv = webViews[_activeTabId.value] ?: return
        wv.evaluateJavascript(MediaSnifferScript.TOGGLE_PLAY_PAUSE_VIDEO_JS) { raw ->
            val state = raw?.trim('"').orEmpty()
            if (state == "playing") onState?.invoke(true)
            else if (state == "paused") onState?.invoke(false)
        }
    }

    fun setFullscreenWebVideoSpeed(speed: Float) {
        webViews[_activeTabId.value]?.evaluateJavascript(MediaSnifferScript.setActiveVideoSpeedJs(speed), null)
    }

    fun setFullscreenWebVideoObjectFit(fit: String) {
        webViews[_activeTabId.value]?.evaluateJavascript(MediaSnifferScript.setActiveVideoObjectFitJs(fit), null)
    }

    fun queryFullscreenVideoState(
        onResult: (currentMs: Long, durationMs: Long, isPlaying: Boolean, playbackRate: Float) -> Unit
    ) {
        val wv = webViews[_activeTabId.value] ?: return
        wv.evaluateJavascript(MediaSnifferScript.queryActiveVideoStateJs()) { raw ->
            val cleaned = raw?.trim('"').orEmpty()
            val parts = cleaned.split('|')
            if (parts.size >= 4) {
                val cur = parts[0].toLongOrNull() ?: 0L
                val dur = parts[1].toLongOrNull() ?: 0L
                val playing = parts[2] != "1"
                val rate = parts[3].toFloatOrNull() ?: 1.0f
                onResult(cur, dur, playing, rate)
            }
        }
    }

    fun resetActiveWebViewViewport() {
        val tabId = _activeTabId.value
        val wv = webViews[tabId] ?: return
        val performReset = {
            if (webViews[tabId] === wv && _fullscreenCustomView.value == null) {
                wv.layoutParams = ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT
                )
                wv.settings.useWideViewPort = true
                wv.settings.loadWithOverviewMode = true
                wv.requestLayout()
                wv.evaluateJavascript(MediaSnifferScript.RESET_VIEWPORT_ZOOM_JS, null)
                @Suppress("DEPRECATION")
                val density = app.resources.displayMetrics.density
                @Suppress("DEPRECATION")
                if (wv.scale > density * 1.08f) {
                    var safety = 0
                    while (wv.canZoomOut() && safety < 6) {
                        wv.zoomOut()
                        safety++
                        @Suppress("DEPRECATION")
                        if (wv.scale <= density * 1.05f) break
                    }
                }
            }
        }
        mainHandler.post(performReset)
        mainHandler.postDelayed(performReset, 100L)
        mainHandler.postDelayed(performReset, 280L)
    }

    fun exitFullscreenCustomView() {
        webViews[_activeTabId.value]?.evaluateJavascript(
            MediaSnifferScript.setFullscreenControlsSuppressedJs(false),
            null
        )
        _fullscreenCustomView.value = null
        fullscreenCallback?.onCustomViewHidden()
        fullscreenCallback = null
        resetActiveWebViewViewport()
    }

    fun navigate(rawInput: String, tabId: String = _activeTabId.value) {
        val resolved = SmartUrlUtils.resolveInput(
            rawInput = rawInput,
            searchEngineBase = settings.value.searchEngineUrl,
            safeSearchOff = settings.value.keepGoogleSafeSearchOff
        )
        tabMediaDedup[tabId]?.clear()
        lastSafeSearchRewrite.remove(tabId)
        val oldThumbPath = _tabs.value.firstOrNull { it.id == tabId }?.thumbnailPath
        if (!oldThumbPath.isNullOrBlank()) {
            viewModelScope.launch(Dispatchers.IO) { runCatching { File(oldThumbPath).delete() } }
        }
        updateTab(tabId) {
            it.copy(
                url = resolved,
                title = if (SmartUrlUtils.isHomeUrl(resolved)) "New Tab" else SmartUrlUtils.extractDisplayUrl(resolved),
                detectedMedia = emptyList(),
                drmDetectedOnPage = false,
                vaultPromptDismissedForUrl = "",
                blockedCount = 0,
                thumbnailPath = null
            )
        }
        _barsVisible.value = true
        if (!SmartUrlUtils.isHomeUrl(resolved)) {
            val wv = getOrCreateWebView(tabId)
            wv.loadUrl(resolved)
        }
        clearSuggestions()
        persistTabsAsync()
    }

    fun goHome() {
        navigate(settings.value.homePageUrl)
    }

    fun goBack(): Boolean {
        val active = getActiveTab() ?: return false
        if (_fullscreenCustomView.value != null) {
            exitFullscreenCustomView()
            return true
        }
        if (SmartUrlUtils.isHomeUrl(active.url)) return false
        val wv = webViews[active.id]
        return if (wv != null && wv.canGoBack()) {
            wv.goBack()
            true
        } else {
            navigate(SmartUrlUtils.HOME_URL, active.id)
            true
        }
    }

    fun goForward() {
        val active = getActiveTab() ?: return
        webViews[active.id]?.let { wv ->
            if (wv.canGoForward()) wv.goForward()
        }
    }

    fun reloadOrStop() {
        val active = getActiveTab() ?: return
        if (SmartUrlUtils.isHomeUrl(active.url)) return
        val wv = webViews[active.id] ?: return
        if (active.isLoading) wv.stopLoading() else wv.reload()
    }

    fun reloadForce() {
        val active = getActiveTab() ?: return
        if (!SmartUrlUtils.isHomeUrl(active.url)) {
            webViews[active.id]?.reload()
        }
    }

    fun toggleDesktopSite() {
        val active = getActiveTab() ?: return
        val next = !active.isDesktopMode
        updateTab(active.id) { it.copy(isDesktopMode = next) }
        webViews[active.id]?.let { wv ->
            wv.settings.userAgentString = if (next) desktopUserAgent else defaultMobileUa
            if (!SmartUrlUtils.isHomeUrl(active.url)) wv.reload()
        }
    }

    fun toggleFindInPage(show: Boolean) {
        if (!show) {
            webViews[_activeTabId.value]?.clearMatches()
            _findState.value = FindInPageState(active = false)
        } else {
            _findState.update { it.copy(active = true) }
        }
    }

    fun updateFindQuery(query: String) {
        _findState.update { it.copy(query = query) }
        val wv = webViews[_activeTabId.value] ?: return
        if (query.isBlank()) {
            wv.clearMatches()
            _findState.update { it.copy(activeMatchIndex = 0, totalMatches = 0) }
        } else {
            wv.findAllAsync(query)
        }
    }

    fun findNext(forward: Boolean) {
        webViews[_activeTabId.value]?.findNext(forward)
    }

    fun openNewTab(
        url: String = SmartUrlUtils.HOME_URL,
        isIncognito: Boolean = false,
        switchToIt: Boolean = true
    ): BrowserTabState {
        val resolved = if (url == SmartUrlUtils.HOME_URL) url else SmartUrlUtils.resolveInput(
            rawInput = url,
            searchEngineBase = settings.value.searchEngineUrl,
            safeSearchOff = settings.value.keepGoogleSafeSearchOff
        )
        val tab = BrowserTabState(
            title = if (isIncognito) "Private Tab" else "New Tab",
            url = resolved,
            isIncognito = isIncognito
        )
        _tabs.update { it + tab }
        if (switchToIt) {
            val prev = getActiveTab()
            if (prev != null) {
                webViews[prev.id]?.let { prevWv ->
                    if (!prev.isIncognito && !SmartUrlUtils.isHomeUrl(prev.url)) {
                        captureTabThumbnail(prev.id, prevWv)
                    }
                    prevWv.onPause()
                }
            }
            _activeTabId.value = tab.id
            _barsVisible.value = true
        }
        if (!SmartUrlUtils.isHomeUrl(resolved)) {
            val wv = getOrCreateWebView(tab.id)
            if (switchToIt) wv.onResume()
            wv.loadUrl(resolved)
        }
        persistTabsAsync()
        return tab
    }

    fun switchToTab(tabId: String) {
        val prev = getActiveTab()
        if (prev != null && prev.id != tabId) {
            webViews[prev.id]?.let { prevWv ->
                if (!prev.isIncognito && !SmartUrlUtils.isHomeUrl(prev.url)) {
                    captureTabThumbnail(prev.id, prevWv)
                }
                prevWv.onPause()
            }
        }
        _activeTabId.value = tabId
        webViews[tabId]?.onResume()
        _barsVisible.value = true
        updateTab(tabId) { it.copy(lastAccessedAt = System.currentTimeMillis()) }
        persistTabsAsync()
    }

    fun captureActiveTabPreviewNow() {
        val active = getActiveTab() ?: return
        if (active.isIncognito || SmartUrlUtils.isHomeUrl(active.url)) return
        webViews[active.id]?.let { captureTabThumbnail(active.id, it) }
    }

    fun switchAdjacentTab(delta: Int): Boolean {
        val list = _tabs.value
        if (list.size <= 1) return false
        val idx = list.indexOfFirst { it.id == _activeTabId.value }
        if (idx == -1) return false
        val nextIdx = (idx + delta).coerceIn(0, list.lastIndex)
        if (nextIdx == idx) return false
        switchToTab(list[nextIdx].id)
        return true
    }

    fun closeTab(tabId: String) {
        val currentList = _tabs.value
        val target = currentList.firstOrNull { it.id == tabId } ?: return
        destroyWebView(tabId)
        target.thumbnailPath?.let { runCatching { File(it).delete() } }

        val remaining = currentList.filterNot { it.id == tabId }
        val wasIncognito = target.isIncognito

        if (remaining.isEmpty()) {
            val fresh = BrowserTabState(isIncognito = false)
            _tabs.value = listOf(fresh)
            _activeTabId.value = fresh.id
        } else {
            _tabs.value = remaining
            if (_activeTabId.value == tabId) {
                val sameType = remaining.lastOrNull { it.isIncognito == wasIncognito }
                _activeTabId.value = (sameType ?: remaining.last()).id
            }
        }
        if (wasIncognito && remaining.none { it.isIncognito }) {
            wipeIncognitoData()
        }
        persistTabsAsync()
    }

    fun closeAllTabs(incognitoOnly: Boolean) {
        val current = _tabs.value
        val toClose = if (incognitoOnly) current.filter { it.isIncognito } else current
        toClose.forEach { tab ->
            destroyWebView(tab.id)
            tab.thumbnailPath?.let { runCatching { File(it).delete() } }
        }
        val remaining = current.filterNot { it in toClose }
        if (remaining.isEmpty()) {
            val fresh = BrowserTabState(isIncognito = false)
            _tabs.value = listOf(fresh)
            _activeTabId.value = fresh.id
        } else {
            _tabs.value = remaining
            if (remaining.none { it.id == _activeTabId.value }) {
                _activeTabId.value = remaining.last().id
            }
        }
        if (incognitoOnly || toClose.any { it.isIncognito }) {
            wipeIncognitoData()
        }
        persistTabsAsync()
    }

    private fun destroyWebView(tabId: String) {
        tabMediaDedup.remove(tabId)
        lastSafeSearchRewrite.remove(tabId)
        webViews.remove(tabId)?.let { wv ->
            (wv.parent as? ViewGroup)?.removeView(wv)
            wv.stopLoading()
            wv.clearHistory()
            wv.removeAllViews()
            wv.destroy()
        }
    }

    private fun wipeIncognitoData() {
        val normalHosts = _tabs.value
            .filter { !it.isIncognito }
            .mapNotNull { SmartUrlUtils.extractHost(it.url).takeIf { h -> h.isNotBlank() } }
            .toSet()

        val cookieManager = CookieManager.getInstance()
        incognitoVisitedHosts.forEach { host ->
            if (host !in normalHosts) {
                cookieManager.setCookie("https://$host", "x=; Max-Age=0")
                cookieManager.setCookie("http://$host", "x=; Max-Age=0")
                runCatching { WebStorage.getInstance().deleteOrigin("https://$host") }
            }
        }
        incognitoVisitedHosts.clear()
        cookieManager.flush()
    }

    fun clearAllBrowserData(clearHistory: Boolean, clearCacheAndCookies: Boolean) {
        viewModelScope.launch(Dispatchers.IO) {
            if (clearHistory) browserRepo.clearAllHistory()
        }
        if (clearCacheAndCookies) {
            mainHandler.post {
                CookieManager.getInstance().removeAllCookies(null)
                CookieManager.getInstance().flush()
                WebStorage.getInstance().deleteAllData()
                webViews.values.forEach {
                    it.clearCache(true)
                    it.clearFormData()
                }
            }
        }
    }

    fun querySuggestions(text: String) {
        if (text.isBlank()) {
            _suggestions.value = emptyList()
            return
        }
        viewModelScope.launch(Dispatchers.IO) {
            _suggestions.value = browserRepo.getSuggestions(text)
        }
    }

    fun clearSuggestions() {
        _suggestions.value = emptyList()
    }

    fun saveBookmark(id: Long = 0, title: String, url: String, folder: String, isSpeedDial: Boolean) {
        viewModelScope.launch(Dispatchers.IO) {
            browserRepo.saveBookmark(id, title, url, folder, isSpeedDial)
        }
    }

    fun deleteBookmark(bookmark: BookmarkEntity) {
        viewModelScope.launch(Dispatchers.IO) {
            browserRepo.deleteBookmark(bookmark)
        }
    }

    fun deleteBookmarks(list: List<BookmarkEntity>) {
        if (list.isEmpty()) return
        viewModelScope.launch(Dispatchers.IO) {
            list.forEach { browserRepo.deleteBookmark(it) }
        }
    }

    fun toggleBookmarkForActiveTab() {
        val active = getActiveTab() ?: return
        if (SmartUrlUtils.isHomeUrl(active.url)) return
        viewModelScope.launch(Dispatchers.IO) {
            val existing = browserRepo.getBookmarkByUrl(active.url)
            if (existing != null) browserRepo.deleteBookmark(existing)
            else browserRepo.saveBookmark(
                title = active.title,
                url = active.url,
                folder = "Favorites",
                isSpeedDial = false
            )
        }
    }

    private fun updateTab(tabId: String, transform: (BrowserTabState) -> BrowserTabState) {
        _tabs.update { list -> list.map { if (it.id == tabId) transform(it) else it } }
    }

    private fun persistTabsAsync() {
        viewModelScope.launch(Dispatchers.IO) {
            val activeId = _activeTabId.value
            val entities = _tabs.value
                .filter { !it.isIncognito }
                .mapIndexed { idx, t ->
                    TabEntity(
                        id = t.id,
                        title = t.title,
                        url = t.url,
                        isIncognito = false,
                        isActive = t.id == activeId,
                        sortOrder = idx,
                        lastAccessedAt = t.lastAccessedAt,
                        thumbnailPath = t.thumbnailPath
                    )
                }
            browserRepo.persistNormalTabs(entities)
        }
    }

    private fun captureTabThumbnail(tabId: String, webView: WebView) {
        if (webView.width <= 0 || webView.height <= 0) return
        val oldPath = _tabs.value.firstOrNull { it.id == tabId }?.thumbnailPath
        runCatching {
            val w = 320
            val h = ((webView.height.toFloat() / webView.width.toFloat()) * w).toInt().coerceIn(180, 560)
            val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.RGB_565)
            val canvas = android.graphics.Canvas(bmp)
            val scale = w.toFloat() / webView.width.toFloat()
            canvas.scale(scale, scale)
            webView.draw(canvas)
            viewModelScope.launch(Dispatchers.IO) {
                val outFile = File(vaultStorage.tabThumbsDir, "tab_${tabId}_${System.currentTimeMillis()}.jpg")
                FileOutputStream(outFile).use { fos ->
                    bmp.compress(Bitmap.CompressFormat.JPEG, 72, fos)
                }
                bmp.recycle()
                updateTab(tabId) { it.copy(thumbnailPath = outFile.absolutePath) }
                if (!oldPath.isNullOrBlank() && oldPath != outFile.absolutePath) {
                    runCatching { File(oldPath).delete() }
                }
            }
        }
    }

    private fun isHostInSet(url: String?, hostSet: Set<String>): Boolean {
        if (url.isNullOrBlank() || hostSet.isEmpty()) return false
        var current = SmartUrlUtils.extractHost(url).lowercase().removePrefix("www.")
        while (current.contains('.')) {
            if (current in hostSet) return true
            current = current.substringAfter('.')
        }
        return false
    }

    private fun applyForceDarkToAllWebViews(s: BrowserSettings) {
        mainHandler.post {
            webViews.forEach { (tabId, wv) ->
                val url = wv.url ?: _tabs.value.firstOrNull { it.id == tabId }?.url.orEmpty()
                applyForceDarkToWebView(wv, s, url)
                applyForceDarkCssIfNeeded(wv, s, url)
            }
        }
    }

    private fun applyForceDarkToWebView(wv: WebView, s: BrowserSettings, pageUrl: String = "") {
        val targetUrl = pageUrl.ifBlank { wv.url.orEmpty() }
        val excluded = isHostInSet(targetUrl, s.darkModeExcludedHosts)
        val forced = isHostInSet(targetUrl, s.darkModeForcedHosts)
        val wantDark = !excluded && (forced || s.forceDarkWebpages)

        if (WebViewFeature.isFeatureSupported(WebViewFeature.ALGORITHMIC_DARKENING)) {
            WebSettingsCompat.setAlgorithmicDarkeningAllowed(wv.settings, wantDark)
        } else if (WebViewFeature.isFeatureSupported(WebViewFeature.FORCE_DARK)) {
            @Suppress("DEPRECATION")
            WebSettingsCompat.setForceDark(
                wv.settings,
                if (wantDark) WebSettingsCompat.FORCE_DARK_ON else WebSettingsCompat.FORCE_DARK_OFF
            )
        }
    }

    private fun applyForceDarkCssIfNeeded(wv: WebView, s: BrowserSettings, pageUrl: String = "") {
        val targetUrl = pageUrl.ifBlank { wv.url.orEmpty() }
        val excluded = isHostInSet(targetUrl, s.darkModeExcludedHosts)
        val forced = isHostInSet(targetUrl, s.darkModeForcedHosts)
        val script = when {
            excluded -> MediaSnifferScript.REMOVE_FORCE_DARK_CSS_JS
            forced -> MediaSnifferScript.smartDarkModeJs(forceApply = true)
            s.forceDarkWebpages -> MediaSnifferScript.smartDarkModeJs(forceApply = false)
            else -> MediaSnifferScript.REMOVE_FORCE_DARK_CSS_JS
        }
        wv.evaluateJavascript(script, null)
    }

    override fun onCleared() {
        PlayerActivity.onPositionSync = null
        webViews.keys.toList().forEach { destroyWebView(it) }
        super.onCleared()
    }
}
