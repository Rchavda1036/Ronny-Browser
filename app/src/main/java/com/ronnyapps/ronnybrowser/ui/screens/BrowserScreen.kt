package com.ronnyapps.ronnybrowser.ui.screens

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.view.MotionEvent
import android.view.ViewGroup
import android.webkit.PermissionRequest
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DesktopWindows
import androidx.compose.material.icons.rounded.FindInPage
import androidx.compose.material.icons.rounded.FolderSpecial
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout
import com.ronnyapps.ronnybrowser.R
import com.ronnyapps.ronnybrowser.browser.BrowserViewModel
import com.ronnyapps.ronnybrowser.browser.WebLongPressTarget
import com.ronnyapps.ronnybrowser.core.SmartUrlUtils
import com.ronnyapps.ronnybrowser.data.local.BookmarkEntity
import com.ronnyapps.ronnybrowser.data.local.DownloadStatus
import com.ronnyapps.ronnybrowser.data.repository.AppThemeId
import com.ronnyapps.ronnybrowser.data.repository.OmniboxSuggestion
import com.ronnyapps.ronnybrowser.data.repository.PasscodeScope
import com.ronnyapps.ronnybrowser.media.MediaKind
import com.ronnyapps.ronnybrowser.media.MediaSniffer
import com.ronnyapps.ronnybrowser.player.PlayerActivity
import com.ronnyapps.ronnybrowser.player.WebFullscreenOverlay
import com.ronnyapps.ronnybrowser.ui.components.DownloadPieProgress
import com.ronnyapps.ronnybrowser.ui.components.MediaDownloadSheet
import com.ronnyapps.ronnybrowser.ui.components.RollingNumberText
import com.ronnyapps.ronnybrowser.ui.components.RonnyStatusPillController
import com.ronnyapps.ronnybrowser.ui.components.StatusPillTone
import com.ronnyapps.ronnybrowser.ui.icons.RonnyIcons
import com.ronnyapps.ronnybrowser.ui.theme.LocalRonnyColors
import com.ronnyapps.ronnybrowser.ui.theme.LocalRonnyHaptics
import com.ronnyapps.ronnybrowser.ui.theme.RonnyMotion
import com.ronnyapps.ronnybrowser.ui.theme.contrastInkFor
import com.ronnyapps.ronnybrowser.ui.theme.ronnyPressScale
import com.ronnyapps.ronnybrowser.ui.theme.ronnySpecularBorder
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private enum class AppOverlayScreen {
    BROWSER,
    TABS,
    VAULT,
    BOOKMARKS,
    HISTORY,
    SETTINGS
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BrowserScreen(
    viewModel: BrowserViewModel,
    openVaultTrigger: Boolean,
    vaultRelockTick: Int = 0,
    onConsumeVaultTrigger: () -> Unit
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val haptics = LocalRonnyHaptics.current
    val ext = LocalRonnyColors.current
    val scope = rememberCoroutineScope()

    val tabs by viewModel.tabs.collectAsState()
    val activeTabId by viewModel.activeTabId.collectAsState()
    val activeTab by remember(tabs, activeTabId) {
        derivedStateOf { tabs.firstOrNull { it.id == activeTabId } ?: tabs.firstOrNull() }
    }
    val settings by viewModel.settings.collectAsState()
    val bookmarks by viewModel.bookmarks.collectAsState()
    val speedDial by viewModel.speedDial.collectAsState()
    val bookmarkFolders by viewModel.bookmarkFolders.collectAsState()
    val history by viewModel.history.collectAsState()
    val frequentlyVisited by viewModel.frequentlyVisited.collectAsState()
    val vaultFolders by viewModel.vaultFolders.collectAsState()
    val suggestions by viewModel.suggestions.collectAsState()
    val barsVisible by viewModel.barsVisible.collectAsState()
    val findState by viewModel.findState.collectAsState()
    val fullscreenView by viewModel.fullscreenCustomView.collectAsState()
    val downloadAgg by viewModel.downloadEngine.aggregateProgress.collectAsState()
    val allDownloads by viewModel.downloadEngine.allDownloads.collectAsState()
    val openSheetTick by viewModel.openDownloadSheetTick.collectAsState()
    val pendingFileChooser by viewModel.pendingFileChooser.collectAsState()
    val pendingWebPermission by viewModel.pendingWebPermission.collectAsState()
    val pendingGeolocation by viewModel.pendingGeolocation.collectAsState()
    val longPressTarget by viewModel.longPressTarget.collectAsState()

    var currentScreen by remember { mutableStateOf(AppOverlayScreen.BROWSER) }
    var vaultInitialQueue by remember { mutableStateOf(false) }
    var vaultUnlocked by remember { mutableStateOf(false) }
    var omniboxFocused by remember { mutableStateOf(false) }
    var omniboxInput by remember { mutableStateOf("") }
    var ronnySheetOpen by remember { mutableStateOf(false) }
    var quickThemeSheetOpen by remember { mutableStateOf(false) }
    var mediaSheetOpen by remember { mutableStateOf(false) }
    var showBookmarkEditor by remember { mutableStateOf(false) }
    var shareCopyExpanded by remember { mutableStateOf(false) }

    val anySheetOpen by remember {
        derivedStateOf { ronnySheetOpen || quickThemeSheetOpen || mediaSheetOpen || longPressTarget != null }
    }
    val sheetScrim = remember(ext.isDark) {
        Color.Black.copy(alpha = if (ext.isDark) 0.45f else 0.32f)
    }

    val activeUrl = activeTab?.url ?: SmartUrlUtils.HOME_URL
    val isHome = SmartUrlUtils.isHomeUrl(activeUrl)
    val isIncognito = activeTab?.isIncognito == true
    val accent = if (isIncognito) ext.incognitoAccent else ext.accentPrimary
    val onAccent = remember(accent) { contrastInkFor(accent) }
    val chromeBg = if (isIncognito) ext.incognitoBg else MaterialTheme.colorScheme.surface
    val chromeInk = if (isIncognito) ext.onIncognitoBg else MaterialTheme.colorScheme.onSurface
    val pillBg = if (isIncognito) ext.incognitoSurface else MaterialTheme.colorScheme.surfaceContainerHigh

    val isBookmarked = remember(bookmarks, activeUrl) {
        !isHome && bookmarks.any { it.url == activeUrl }
    }
    val activeHost = remember(activeUrl) { SmartUrlUtils.extractHost(activeUrl) }
    val siteAdBlockEnabled = remember(settings, activeUrl) {
        settings.adBlockEnabled && !viewModel.adBlocker.isSiteWhitelisted(activeUrl, settings.adBlockWhitelistedHosts)
    }
    val isDownloadBlockedSite = remember(activeUrl) {
        MediaSniffer.isDownloadBlockedUrl(activeUrl)
    }
    val nonDrmMedia = remember(activeTab?.detectedMedia, isDownloadBlockedSite) {
        if (isDownloadBlockedSite) emptyList()
        else activeTab?.detectedMedia?.filter { !it.isDrmProtected }.orEmpty()
    }
    val hasDetectedMedia = !isHome && !isDownloadBlockedSite && nonDrmMedia.isNotEmpty()

    val notifPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
        onResult = { }
    )

    val multiFileChooserLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments(),
        onResult = { uris ->
            viewModel.resolvePendingFileChooser(if (uris.isEmpty()) null else uris.toTypedArray())
        }
    )

    val singleFileChooserLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent(),
        onResult = { uri ->
            viewModel.resolvePendingFileChooser(uri?.let { arrayOf(it) })
        }
    )

    val webRuntimePermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions(),
        onResult = { grantedMap ->
            viewModel.resolvePendingWebPermission(grantedMap.isNotEmpty() && grantedMap.values.any { it })
        }
    )

    val geoRuntimePermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions(),
        onResult = { grantedMap ->
            viewModel.resolvePendingGeolocation(grantedMap.values.any { it })
        }
    )

    LaunchedEffect(pendingFileChooser) {
        val req = pendingFileChooser ?: return@LaunchedEffect
        val cleaned = req.acceptTypes
            .map { it.trim() }
            .filter { it.isNotBlank() && it.contains('/') }
        val mimeTypes = if (cleaned.isEmpty() || cleaned.any { it == "*/*" }) arrayOf("*/*") else cleaned.toTypedArray()
        runCatching {
            if (req.allowMultiple) {
                multiFileChooserLauncher.launch(mimeTypes)
            } else {
                singleFileChooserLauncher.launch(mimeTypes.first())
            }
        }.onFailure {
            viewModel.resolvePendingFileChooser(null)
        }
    }

    fun copyToClipboard(label: String, text: String, toastMessage: String) {
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        cm.setPrimaryClip(ClipData.newPlainText(label, text))
        RonnyStatusPillController.show(toastMessage, RonnyIcons.Copy, StatusPillTone.ACCENT)
    }

    fun shareLink(url: String) {
        runCatching {
            context.startActivity(
                Intent.createChooser(
                    Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_TEXT, url)
                    },
                    "Share Link"
                )
            )
        }
    }

    fun ensureNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    fun openVaultScreen(showQueue: Boolean) {
        vaultInitialQueue = showQueue
        vaultUnlocked = false
        currentScreen = AppOverlayScreen.VAULT
    }

    LaunchedEffect(vaultRelockTick) {
        if (vaultRelockTick > 0) {
            vaultUnlocked = false
        }
    }

    LaunchedEffect(openVaultTrigger) {
        if (openVaultTrigger) {
            openVaultScreen(downloadAgg.activeCount > 0)
            onConsumeVaultTrigger()
        }
    }

    // Inline on-page video Download button opens the Vault Download Sheet directly
    LaunchedEffect(openSheetTick) {
        if (openSheetTick > 0 && !isDownloadBlockedSite) {
            mediaSheetOpen = true
        }
    }

    BackHandler(enabled = true) {
        when {
            fullscreenView != null -> viewModel.exitFullscreenCustomView()
            omniboxFocused -> {
                omniboxFocused = false
                viewModel.clearSuggestions()
            }
            longPressTarget != null -> viewModel.clearLongPressTarget()
            mediaSheetOpen -> mediaSheetOpen = false
            quickThemeSheetOpen -> quickThemeSheetOpen = false
            ronnySheetOpen -> ronnySheetOpen = false
            findState.active -> viewModel.toggleFindInPage(false)
            currentScreen != AppOverlayScreen.BROWSER -> {
                if (currentScreen == AppOverlayScreen.VAULT) vaultUnlocked = false
                currentScreen = AppOverlayScreen.BROWSER
            }
            else -> viewModel.goBack()
        }
    }

    val blurModifier = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && anySheetOpen) {
        Modifier.blur(8.dp)
    } else {
        Modifier
    }

    Box(modifier = Modifier.fillMaxSize()) {
        AnimatedContent(
            targetState = currentScreen,
            transitionSpec = {
                val returningToBrowser = targetState == AppOverlayScreen.BROWSER
                val dir = if (returningToBrowser) -1 else 1
                (slideInHorizontally(RonnyMotion.impactIntOffset()) { it / 5 * dir } +
                    scaleIn(initialScale = 0.96f, animationSpec = RonnyMotion.weightedFloat()) +
                    fadeIn(RonnyMotion.ScreenFade)) togetherWith
                    (slideOutHorizontally(RonnyMotion.weightedIntOffset()) { -it / 6 * dir } +
                        scaleOut(targetScale = 0.96f, animationSpec = RonnyMotion.weightedFloat()) +
                        fadeOut(RonnyMotion.ScreenFade))
            },
            label = "app_overlay_screen",
            modifier = Modifier.fillMaxSize().then(blurModifier)
        ) { screen ->
            when (screen) {
                AppOverlayScreen.TABS -> TabSwitcherOverlay(
                    tabs = tabs,
                    activeTabId = activeTabId,
                    initialIncognitoMode = isIncognito,
                    onSelectTab = { viewModel.switchToTab(it) },
                    onCloseTab = { viewModel.closeTab(it) },
                    onNewTab = { priv -> viewModel.openNewTab(isIncognito = priv) },
                    onCloseAll = { priv -> viewModel.closeAllTabs(priv) },
                    onDismiss = { currentScreen = AppOverlayScreen.BROWSER }
                )

                AppOverlayScreen.VAULT -> {
                    val needsVaultPin = settings.passcodeEnabled &&
                        settings.passcodeScope == PasscodeScope.VAULT_ONLY &&
                        settings.passcodeHashHex.isNotBlank() &&
                        !vaultUnlocked

                    if (needsVaultPin) {
                        PasscodeScreen(
                            mode = PasscodeMode.UNLOCK,
                            title = "Private Vault",
                            subtitle = "Enter your 4-digit passcode to access your Vault",
                            saltBase64 = settings.passcodeSaltBase64,
                            expectedHashHex = settings.passcodeHashHex,
                            biometricEnabled = settings.biometricUnlockEnabled,
                            onUnlocked = { vaultUnlocked = true },
                            onCancel = { currentScreen = AppOverlayScreen.BROWSER }
                        )
                    } else {
                        val activePagePromptMedia = if (!isHome &&
                            !isDownloadBlockedSite &&
                            nonDrmMedia.isNotEmpty() &&
                            activeTab?.vaultPromptDismissedForUrl != activeUrl
                        ) {
                            nonDrmMedia.firstOrNull()
                        } else null

                        VaultDownloadsScreen(
                            showPublicDownloadsInMenus = settings.showPublicDownloadsInMenus,
                            showThumbnails = settings.showVaultThumbnails,
                            vaultGridMode = settings.vaultGridMode,
                            onChangeVaultGridMode = { mode ->
                                scope.launch { viewModel.settingsRepo.setVaultGridMode(mode) }
                            },
                            onToggleShowThumbnails = {
                                scope.launch {
                                    viewModel.settingsRepo.setShowVaultThumbnails(!settings.showVaultThumbnails)
                                }
                            },
                            initialTabQueue = vaultInitialQueue,
                            currentPageMedia = activePagePromptMedia,
                            currentPageMediaCount = nonDrmMedia.size,
                            onDownloadCurrentPageMedia = { mediaSheetOpen = true },
                            onDismissCurrentPageMedia = { viewModel.dismissVaultPromptForCurrentPage() },
                            onOpenSourcePage = { url ->
                                vaultUnlocked = false
                                currentScreen = AppOverlayScreen.BROWSER
                                viewModel.openNewTab(url = url, isIncognito = false, switchToIt = true)
                            },
                            onBack = {
                                vaultUnlocked = false
                                currentScreen = AppOverlayScreen.BROWSER
                            }
                        )
                    }
                }

                AppOverlayScreen.BOOKMARKS -> BookmarksScreen(
                    bookmarks = bookmarks,
                    folders = bookmarkFolders,
                    onBack = { currentScreen = AppOverlayScreen.BROWSER },
                    onOpenUrl = { viewModel.navigate(it) },
                    onSaveBookmark = { id, t, u, f, p -> viewModel.saveBookmark(id, t, u, f, p) },
                    onDeleteBookmark = { viewModel.deleteBookmark(it) }
                )

                AppOverlayScreen.HISTORY -> HistoryScreen(
                    history = history,
                    onBack = { currentScreen = AppOverlayScreen.BROWSER },
                    onOpenUrl = { viewModel.navigate(it) },
                    onDeleteItem = { entry -> scope.launch { viewModel.browserRepo.deleteHistoryEntry(entry) } },
                    onClearAll = { clearCache -> viewModel.clearAllBrowserData(true, clearCache) }
                )

                AppOverlayScreen.SETTINGS -> SettingsScreen(
                    settings = settings,
                    activeHost = if (isHome) "" else activeHost,
                    onBack = { currentScreen = AppOverlayScreen.BROWSER },
                    onClearData = { h, c -> viewModel.clearAllBrowserData(h, c) }
                )

                AppOverlayScreen.BROWSER -> {
                    BoxWithConstraints(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(if (isIncognito) ext.incognitoBg else MaterialTheme.colorScheme.background)
                    ) {
                        val isTablet = maxWidth >= 600.dp
                        val showTopBar = !isHome || isTablet
                        val topBarHeightPx = remember(density) { with(density) { 62.dp.toPx() } }
                        val bottomHidePx = remember(density) { with(density) { 104.dp.toPx() } }
                        // GPU-only bar reveal progress: ZERO WebView layout/height/padding animation!
                        val barReveal by animateFloatAsState(
                            targetValue = if (barsVisible) 1f else 0f,
                            animationSpec = RonnyMotion.impactFloat(),
                            label = "bar_reveal"
                        )

                        Box(modifier = Modifier.fillMaxSize()) {
                            // Main Content fills full screen with static insets; glides purely on GPU graphicsLayer!
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .then(if (!isHome || isTablet) Modifier.statusBarsPadding() else Modifier)
                                    .graphicsLayer {
                                        translationY = if (!isHome) barReveal * topBarHeightPx else 0f
                                    }
                            ) {
                                AnimatedContent(
                                    targetState = Triple(activeTab?.id.orEmpty(), isHome, isIncognito),
                                    transitionSpec = {
                                        (fadeIn(RonnyMotion.ScreenFade) +
                                            scaleIn(initialScale = 0.985f, animationSpec = RonnyMotion.weightedFloat())) togetherWith
                                            fadeOut(RonnyMotion.ScreenFade)
                                    },
                                    label = "browser_content"
                                ) { (tabId, home, incognito) ->
                                    if (home || tabId.isBlank()) {
                                        HomePage(
                                            isIncognito = incognito,
                                            speedDial = speedDial,
                                            frequentlyVisited = frequentlyVisited,
                                            logoOnlyMode = settings.homeLogoOnlyMode,
                                            speedDialColumns = settings.homeSpeedDialColumns,
                                            speedDialRows = settings.homeSpeedDialRows,
                                            showFrequentlyVisited = settings.homeShowFrequentlyVisited,
                                            showShortcutLabels = settings.homeShowShortcutLabels,
                                            onFocusSearch = {
                                                haptics.tap()
                                                omniboxInput = ""
                                                omniboxFocused = true
                                            },
                                            onOpenUrl = {
                                                haptics.tap()
                                                viewModel.navigate(it)
                                            },
                                            onSaveBookmark = { id, t, u, f, p ->
                                                haptics.confirm()
                                                viewModel.saveBookmark(id, t, u, f, p)
                                            },
                                            onDeleteBookmark = { viewModel.deleteBookmark(it) },
                                            onDeleteBookmarks = { viewModel.deleteBookmarks(it) }
                                        )
                                    } else {
                                        WebViewContainerWithRefresh(
                                            tabId = tabId,
                                            isLoading = activeTab?.isLoading == true,
                                            accentArgb = accent.toArgb(),
                                            surfaceArgb = MaterialTheme.colorScheme.surfaceContainer.toArgb(),
                                            viewModel = viewModel
                                        )
                                    }
                                }
                            }

                            // Auto-Hiding Top Address Bar (Shield left, URL middle, Bookmark + Reload + Home right)
                            if (showTopBar) {
                                val shieldTint = when {
                                    siteAdBlockEnabled -> Color(0xFF10B981) // Emerald Green active protection
                                    settings.adBlockEnabled -> Color(0xFFF87171) // Soft Red whitelisted site
                                    else -> chromeInk.copy(alpha = 0.45f) // Muted Grey global off
                                }
                                Column(
                                    modifier = Modifier
                                        .align(Alignment.TopCenter)
                                        .fillMaxWidth()
                                        .graphicsLayer {
                                            translationY = -(1f - barReveal) * (topBarHeightPx * 1.6f)
                                            alpha = barReveal.coerceIn(0f, 1f)
                                        }
                                        .background(chromeBg)
                                        .statusBarsPadding()
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(60.dp)
                                            .padding(horizontal = if (isTablet) 18.dp else 10.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        // Left: One-Tap Color-Changing Ad-Blocker Shield
                                        IconButton(
                                            enabled = barsVisible,
                                            onClick = {
                                                haptics.tap()
                                                if (!isHome && activeHost.isNotBlank()) {
                                                    val willEnable = !siteAdBlockEnabled
                                                    scope.launch {
                                                        if (!settings.adBlockEnabled && willEnable) {
                                                            viewModel.settingsRepo.setAdBlockEnabled(true)
                                                            viewModel.settingsRepo.removeAdBlockWhitelistHost(activeHost)
                                                        } else {
                                                            viewModel.settingsRepo.toggleSiteAdBlock(activeHost)
                                                        }
                                                        viewModel.reloadForce()
                                                    }
                                                    RonnyStatusPillController.show(
                                                        message = if (willEnable) "Ad-Block ON • $activeHost" else "Ad-Block OFF • $activeHost",
                                                        icon = if (willEnable) RonnyIcons.ShieldFilled else RonnyIcons.ShieldOff,
                                                        tone = if (willEnable) StatusPillTone.SUCCESS else StatusPillTone.DEFAULT
                                                    )
                                                } else {
                                                    val next = !settings.adBlockEnabled
                                                    scope.launch { viewModel.settingsRepo.setAdBlockEnabled(next) }
                                                    RonnyStatusPillController.show(
                                                        message = if (next) "Stealth Ad-Blocker enabled" else "Ad-Blocker paused",
                                                        icon = if (next) RonnyIcons.ShieldFilled else RonnyIcons.ShieldOff,
                                                        tone = if (next) StatusPillTone.SUCCESS else StatusPillTone.DEFAULT
                                                    )
                                                }
                                            },
                                            modifier = Modifier.size(34.dp)
                                        ) {
                                            com.ronnyapps.ronnybrowser.ui.icons.AnimatedShieldIcon(
                                                enabled = siteAdBlockEnabled,
                                                tint = shieldTint,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }

                                        // Center: Elevated Omnibox Pill
                                        val omniboxShape = RoundedCornerShape(22.dp)
                                        Row(
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(44.dp)
                                                .clip(omniboxShape)
                                                .background(pillBg)
                                                .then(
                                                    if (isIncognito) Modifier.border(1.dp, accent.copy(alpha = 0.35f), omniboxShape)
                                                    else Modifier.ronnySpecularBorder(omniboxShape, width = 0.75.dp)
                                                )
                                                .clickable(enabled = barsVisible) {
                                                    haptics.tap()
                                                    omniboxInput = if (isHome) "" else activeUrl
                                                    omniboxFocused = true
                                                    viewModel.querySuggestions(omniboxInput)
                                                }
                                                .padding(horizontal = 12.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            if (isIncognito) {
                                                Icon(
                                                    RonnyIcons.EyeOff,
                                                    contentDescription = "Private",
                                                    tint = accent,
                                                    modifier = Modifier.size(15.dp)
                                                )
                                                Spacer(Modifier.width(6.dp))
                                            } else if (!isHome && SmartUrlUtils.isSecure(activeUrl)) {
                                                Icon(
                                                    RonnyIcons.Lock,
                                                    contentDescription = "Secure",
                                                    tint = chromeInk.copy(alpha = 0.52f),
                                                    modifier = Modifier.size(13.dp)
                                                )
                                                Spacer(Modifier.width(6.dp))
                                            } else if (isHome) {
                                                Icon(
                                                    RonnyIcons.Search,
                                                    contentDescription = null,
                                                    tint = chromeInk.copy(alpha = 0.52f),
                                                    modifier = Modifier.size(15.dp)
                                                )
                                                Spacer(Modifier.width(6.dp))
                                            }
                                            Text(
                                                text = if (isHome) "Search Google or type URL"
                                                else SmartUrlUtils.extractDisplayUrl(activeUrl).ifBlank { activeUrl },
                                                color = if (isHome) chromeInk.copy(alpha = 0.56f) else chromeInk,
                                                fontSize = 13.5.sp,
                                                fontWeight = if (isHome) FontWeight.Normal else FontWeight.Medium,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f)
                                            )
                                            if ((activeTab?.blockedCount ?: 0) > 0 && siteAdBlockEnabled) {
                                                Spacer(Modifier.width(4.dp))
                                                Text(
                                                    "${activeTab?.blockedCount}",
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = Color(0xFF10B981),
                                                    modifier = Modifier
                                                        .clip(RoundedCornerShape(8.dp))
                                                        .background(Color(0xFF10B981).copy(alpha = 0.14f))
                                                        .padding(horizontal = 5.dp, vertical = 1.5.dp)
                                                )
                                            }
                                        }

                                        // Right: Bookmark Star, Reload/Stop, and Home (moved from bottom dock!)
                                        if (!isHome) {
                                            IconButton(
                                                enabled = barsVisible,
                                                onClick = {
                                                    if (isBookmarked) haptics.tap() else haptics.confirm()
                                                    viewModel.toggleBookmarkForActiveTab()
                                                },
                                                modifier = Modifier.size(32.dp)
                                            ) {
                                                com.ronnyapps.ronnybrowser.ui.icons.AnimatedBookmarkStarIcon(
                                                    bookmarked = isBookmarked,
                                                    tint = if (isBookmarked) Color(0xFFF59E0B) else chromeInk.copy(alpha = 0.68f),
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                            IconButton(
                                                enabled = barsVisible,
                                                onClick = {
                                                    haptics.tap()
                                                    viewModel.reloadOrStop()
                                                },
                                                modifier = Modifier.size(32.dp)
                                            ) {
                                                com.ronnyapps.ronnybrowser.ui.icons.AnimatedReloadStopIcon(
                                                    isLoading = activeTab?.isLoading == true,
                                                    tint = chromeInk.copy(alpha = 0.78f),
                                                    modifier = Modifier.size(17.dp)
                                                )
                                            }
                                        }
                                        IconButton(
                                            enabled = barsVisible,
                                            onClick = {
                                                haptics.tap()
                                                viewModel.goHome()
                                            },
                                            modifier = Modifier.size(32.dp)
                                        ) {
                                            Icon(
                                                RonnyIcons.Home,
                                                contentDescription = "Home",
                                                tint = if (isHome) accent else chromeInk.copy(alpha = 0.85f),
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }

                                    // Thin 2.dp animated loading progress bar integrated along omnibox edge
                                    if (activeTab?.isLoading == true) {
                                        val animProg by animateFloatAsState(
                                            targetValue = (activeTab?.progress?.div(100f) ?: 0.05f).coerceIn(0.05f, 1f),
                                            animationSpec = RonnyMotion.weightedFloat(),
                                            label = "load_bar"
                                        )
                                        LinearProgressIndicator(
                                            progress = { animProg },
                                            color = accent,
                                            trackColor = Color.Transparent,
                                            modifier = Modifier.fillMaxWidth().height(2.dp)
                                        )
                                    }

                                    // Find in Page slide-down bar
                                    AnimatedVisibility(visible = findState.active) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .background(MaterialTheme.colorScheme.surfaceContainer)
                                                .padding(horizontal = 12.dp, vertical = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Icon(RonnyIcons.Search, null, tint = accent, modifier = Modifier.size(18.dp))
                                            BasicTextField(
                                                value = findState.query,
                                                onValueChange = { viewModel.updateFindQuery(it) },
                                                singleLine = true,
                                                textStyle = TextStyle(color = MaterialTheme.colorScheme.onSurface, fontSize = 14.sp),
                                                cursorBrush = SolidColor(accent),
                                                decorationBox = { inner ->
                                                    if (findState.query.isEmpty()) {
                                                        Text("Find in page...", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 14.sp)
                                                    }
                                                    inner()
                                                },
                                                modifier = Modifier.weight(1f)
                                            )
                                            if (findState.query.isNotEmpty()) {
                                                Text(
                                                    "${findState.activeMatchIndex}/${findState.totalMatches}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            IconButton(onClick = { haptics.tick(); viewModel.findNext(false) }, modifier = Modifier.size(30.dp)) {
                                                Icon(RonnyIcons.ChevronUp, "Previous", tint = MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(18.dp))
                                            }
                                            IconButton(onClick = { haptics.tick(); viewModel.findNext(true) }, modifier = Modifier.size(30.dp)) {
                                                Icon(RonnyIcons.ChevronDown, "Next", tint = MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(18.dp))
                                            }
                                            IconButton(onClick = { haptics.tap(); viewModel.toggleFindInPage(false) }, modifier = Modifier.size(30.dp)) {
                                                Icon(RonnyIcons.Close, "Close", tint = MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(18.dp))
                                            }
                                        }
                                    }
                                }
                            }

                            // Exact 5-Button Bottom Navigation Bar (GPU graphicsLayer only — zero relayout!)
                            val swipeOffset = remember { Animatable(0f) }
                            var detentFiredDir by remember { mutableStateOf(0) }
                            val navBg = chromeBg.copy(alpha = 0.96f)
                            val swipeThreshold = 96f
                            val dockShape = if (isTablet) RoundedCornerShape(32.dp) else RoundedCornerShape(0.dp)

                            val dockModifier = if (isTablet) {
                                Modifier
                                    .navigationBarsPadding()
                                    .padding(bottom = 14.dp, start = 16.dp, end = 16.dp)
                                    .widthIn(max = 520.dp)
                                    .fillMaxWidth()
                            } else {
                                Modifier.fillMaxWidth()
                            }

                            Surface(
                                color = navBg,
                                shape = dockShape,
                                shadowElevation = if (isTablet) 12.dp else 0.dp,
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .graphicsLayer {
                                        translationY = (1f - barReveal) * bottomHidePx
                                        alpha = barReveal.coerceIn(0f, 1f)
                                    }
                                    .then(dockModifier)
                                    .ronnySpecularBorder(
                                        shape = dockShape,
                                        width = 0.75.dp
                                    )
                                    .then(if (!isTablet) Modifier.navigationBarsPadding() else Modifier)
                                    .pointerInput(tabs.size, barsVisible) {
                                        if (!barsVisible) return@pointerInput
                                        detectHorizontalDragGestures(
                                            onDragStart = { detentFiredDir = 0 },
                                            onHorizontalDrag = { _, dragAmount ->
                                                val next = (swipeOffset.value + dragAmount * 0.65f).coerceIn(-130f, 130f)
                                                scope.launch { swipeOffset.snapTo(next) }
                                                val crossed = when {
                                                    next > swipeThreshold -> -1
                                                    next < -swipeThreshold -> 1
                                                    else -> 0
                                                }
                                                if (crossed != 0 && crossed != detentFiredDir) {
                                                    detentFiredDir = crossed
                                                    haptics.tick()
                                                } else if (crossed == 0) {
                                                    detentFiredDir = 0
                                                }
                                            },
                                            onDragCancel = {
                                                scope.launch { swipeOffset.animateTo(0f, RonnyMotion.impactFloat()) }
                                            },
                                            onDragEnd = {
                                                val offset = swipeOffset.value
                                                if (offset > swipeThreshold) {
                                                    viewModel.switchAdjacentTab(-1)
                                                } else if (offset < -swipeThreshold) {
                                                    viewModel.switchAdjacentTab(1)
                                                }
                                                scope.launch { swipeOffset.animateTo(0f, RonnyMotion.impactFloat()) }
                                            }
                                        )
                                    }
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(64.dp)
                                        .graphicsLayer { translationX = swipeOffset.value }
                                        .padding(horizontal = if (isTablet) 18.dp else 10.dp),
                                    horizontalArrangement = Arrangement.SpaceAround,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    // 1. Back (<)
                                    val canBack = activeTab?.canGoBack == true || !isHome
                                    IconButton(
                                        onClick = {
                                            haptics.tap()
                                            viewModel.goBack()
                                        },
                                        enabled = canBack && barsVisible
                                    ) {
                                        Icon(
                                            RonnyIcons.ArrowLeft,
                                            contentDescription = "Back",
                                            tint = if (canBack) chromeInk else chromeInk.copy(alpha = 0.28f),
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }

                                    // 2. Forward (>)
                                    val canFwd = activeTab?.canGoForward == true
                                    IconButton(
                                        onClick = {
                                            haptics.tap()
                                            viewModel.goForward()
                                        },
                                        enabled = canFwd && barsVisible
                                    ) {
                                        Icon(
                                            RonnyIcons.ArrowRight,
                                            contentDescription = "Forward",
                                            tint = if (canFwd) chromeInk else chromeInk.copy(alpha = 0.28f),
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }

                                    // 3. Center Hero Ronny Button (R) — untouched!
                                    RonnyHeroButton(
                                        activeDownloadCount = downloadAgg.activeCount,
                                        downloadProgress = downloadAgg.averageProgress,
                                        hasDetectedMedia = hasDetectedMedia,
                                        accent = accent,
                                        onAccent = onAccent,
                                        onClick = {
                                            if (barsVisible) {
                                                haptics.tap()
                                                ronnySheetOpen = true
                                            }
                                        }
                                    )

                                    // 4. Downloads / Private Vault (1-Tap Direct Access + Live Pie-Chart Progress!)
                                    DownloadsDockButton(
                                        activeCount = downloadAgg.activeCount,
                                        progress = downloadAgg.averageProgress,
                                        ink = chromeInk,
                                        accent = accent,
                                        enabled = barsVisible,
                                        onClick = {
                                            haptics.tap()
                                            openVaultScreen(downloadAgg.activeCount > 0)
                                        }
                                    )

                                    // 5. Tabs rolling odometer badge
                                    TabsBadgeButton(
                                        count = tabs.size,
                                        ink = chromeInk,
                                        accent = accent,
                                        onClick = {
                                            if (barsVisible) {
                                                haptics.tap()
                                                viewModel.captureActiveTabPreviewNow()
                                                currentScreen = AppOverlayScreen.TABS
                                            }
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Focused Omnibox Search Overlay with SmoothEase fade
        androidx.compose.animation.AnimatedVisibility(
            visible = omniboxFocused,
            enter = fadeIn(RonnyMotion.SmoothEase),
            exit = fadeOut(RonnyMotion.ScreenFade)
        ) {
            OmniboxSearchOverlay(
                initialText = omniboxInput,
                accent = accent,
                suggestions = suggestions,
                onQueryChange = {
                    omniboxInput = it
                    viewModel.querySuggestions(it)
                },
                onSubmit = { query ->
                    haptics.tap()
                    omniboxFocused = false
                    viewModel.navigate(query)
                },
                onDismiss = {
                    omniboxFocused = false
                    viewModel.clearSuggestions()
                }
            )
        }

        // Unified Aloha-Style Fullscreen HTML5 Video Player Overlay (NO double controls!)
        fullscreenView?.let { customView ->
            val firstMedia = nonDrmMedia.firstOrNull()
            val matchingDl = remember(allDownloads, firstMedia?.url) {
                firstMedia?.let { m -> allDownloads.firstOrNull { it.sourceUrl == m.url } }
            }
            WebFullscreenOverlay(
                customView = customView,
                title = activeTab?.title.orEmpty(),
                seekIntervalSeconds = settings.seekIntervalSeconds,
                accentColor = accent,
                hasDownloadableMedia = !isDownloadBlockedSite && nonDrmMedia.isNotEmpty(),
                isDownloadingCurrent = matchingDl?.downloadStatus == DownloadStatus.DOWNLOADING ||
                    matchingDl?.downloadStatus == DownloadStatus.QUEUED ||
                    matchingDl?.downloadStatus == DownloadStatus.MERGING,
                isSavedCurrent = matchingDl?.downloadStatus == DownloadStatus.COMPLETED,
                onJsSeek = { delta -> viewModel.seekFullscreenWebVideo(delta) },
                onJsSeekToMs = { targetMs -> viewModel.seekToMsFullscreenWebVideo(targetMs) },
                onTogglePlayPause = { cb -> viewModel.togglePlayPauseFullscreenWebVideo(cb) },
                onSetPlaybackSpeed = { rate -> viewModel.setFullscreenWebVideoSpeed(rate) },
                onSetObjectFit = { fit -> viewModel.setFullscreenWebVideoObjectFit(fit) },
                onQueryState = { cb -> viewModel.queryFullscreenVideoState(cb) },
                onOpenDownloadSheet = { mediaSheetOpen = true },
                onExitFullscreen = { viewModel.exitFullscreenCustomView() }
            )
        }
    }

    // Ronny Button (R) Control Center Modal Bottom Sheet (Translucent Scrim — never solid black!)
    if (ronnySheetOpen) {
        ModalBottomSheet(
            onDismissRequest = {
                shareCopyExpanded = false
                ronnySheetOpen = false
            },
            sheetMaxWidth = 480.dp,
            scrimColor = sheetScrim,
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
            contentColor = MaterialTheme.colorScheme.onSurface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .animateContentSize(RonnyMotion.weightedIntSize())
                    .padding(horizontal = 18.dp)
                    .navigationBarsPadding()
            ) {
                // Clean 3x2 Quick Mode Toggles Grid (Theme, Private, Web Dark / AdBlock, Desktop, Share / Copy)
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        QuickToggleTile(
                            icon = RonnyIcons.Palette,
                            label = "Theme",
                            active = false,
                            accent = ext.accentPrimary,
                            staggerIndex = 0,
                            onClick = {
                                haptics.tap()
                                shareCopyExpanded = false
                                ronnySheetOpen = false
                                quickThemeSheetOpen = true
                            },
                            modifier = Modifier.weight(1f)
                        )
                        QuickToggleTile(
                            icon = RonnyIcons.EyeOff,
                            label = "Private",
                            active = isIncognito,
                            accent = ext.incognitoAccent,
                            staggerIndex = 1,
                            onClick = {
                                haptics.tap()
                                shareCopyExpanded = false
                                ronnySheetOpen = false
                                viewModel.openNewTab(isIncognito = !isIncognito)
                            },
                            modifier = Modifier.weight(1f)
                        )
                        QuickToggleTile(
                            icon = RonnyIcons.Moon,
                            label = "Web Dark",
                            active = settings.forceDarkWebpages &&
                                !viewModel.adBlocker.isSiteWhitelisted(activeUrl, settings.darkModeExcludedHosts),
                            accent = ext.accentPrimary,
                            staggerIndex = 2,
                            onClick = {
                                haptics.tap()
                                scope.launch { viewModel.settingsRepo.setForceDarkWebpages(!settings.forceDarkWebpages) }
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        QuickToggleTile(
                            icon = if (siteAdBlockEnabled) RonnyIcons.ShieldFilled else RonnyIcons.ShieldOff,
                            label = "AdBlock",
                            active = siteAdBlockEnabled,
                            accent = Color(0xFF10B981),
                            staggerIndex = 3,
                            onClick = {
                                haptics.tap()
                                if (!isHome && activeHost.isNotBlank()) {
                                    scope.launch {
                                        viewModel.settingsRepo.toggleSiteAdBlock(activeHost)
                                        viewModel.reloadForce()
                                    }
                                } else {
                                    scope.launch { viewModel.settingsRepo.setAdBlockEnabled(!settings.adBlockEnabled) }
                                }
                            },
                            modifier = Modifier.weight(1f)
                        )
                        QuickToggleTile(
                            icon = RonnyIcons.Monitor,
                            label = "Desktop",
                            active = activeTab?.isDesktopMode == true,
                            accent = ext.accentPrimary,
                            staggerIndex = 4,
                            onClick = {
                                haptics.tap()
                                viewModel.toggleDesktopSite()
                                shareCopyExpanded = false
                                ronnySheetOpen = false
                            },
                            modifier = Modifier.weight(1f)
                        )
                        QuickToggleTile(
                            icon = RonnyIcons.Share,
                            label = "Share / Copy",
                            active = shareCopyExpanded,
                            accent = ext.accentPrimary,
                            staggerIndex = 5,
                            onClick = {
                                haptics.tap()
                                if (isHome) {
                                    RonnyStatusPillController.show("Open a webpage to share or copy URL", RonnyIcons.Share, StatusPillTone.DEFAULT)
                                } else {
                                    shareCopyExpanded = !shareCopyExpanded
                                }
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                // Inline Share / Copy URL quick pills when expanded
                AnimatedVisibility(
                    visible = shareCopyExpanded && !isHome,
                    enter = expandVertically(RonnyMotion.weightedIntSize()) + fadeIn(RonnyMotion.ScreenFade),
                    exit = shrinkVertically(RonnyMotion.weightedIntSize()) + fadeOut(RonnyMotion.ScreenFade)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        val chipShape = RoundedCornerShape(14.dp)
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .ronnyPressScale(0.95f)
                                .clip(chipShape)
                                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                                .ronnySpecularBorder(chipShape, width = 0.75.dp)
                                .clickable {
                                    haptics.confirm()
                                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                    cm.setPrimaryClip(ClipData.newPlainText("URL", activeUrl))
                                    shareCopyExpanded = false
                                    ronnySheetOpen = false
                                    RonnyStatusPillController.show("Link copied to clipboard", RonnyIcons.Copy, StatusPillTone.ACCENT)
                                }
                                .padding(vertical = 11.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(RonnyIcons.Copy, null, tint = ext.accentPrimary, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Copy URL", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
                        }
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .ronnyPressScale(0.95f)
                                .clip(chipShape)
                                .background(ext.accentPrimary.copy(alpha = 0.16f))
                                .ronnySpecularBorder(chipShape, width = 0.75.dp, accentGlow = ext.accentPrimary.copy(alpha = 0.4f))
                                .clickable {
                                    haptics.tap()
                                    shareCopyExpanded = false
                                    ronnySheetOpen = false
                                    val send = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(Intent.EXTRA_TEXT, activeUrl)
                                        putExtra(Intent.EXTRA_SUBJECT, activeTab?.title)
                                    }
                                    context.startActivity(Intent.createChooser(send, "Share link"))
                                }
                                .padding(vertical = 11.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(RonnyIcons.Share, null, tint = ext.accentPrimary, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Share Link", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = ext.accentPrimary)
                        }
                    }
                }

                Spacer(Modifier.height(14.dp))
                HorizontalDivider(color = ext.borderSubtle)
                Spacer(Modifier.height(8.dp))

                // Main Menu Action List
                MenuActionRow(
                    icon = RonnyIcons.Folder,
                    label = "Downloads & Private Vault",
                    trailingText = if (downloadAgg.activeCount > 0) {
                        "${downloadAgg.activeCount} active • ${(downloadAgg.averageProgress * 100).toInt()}%"
                    } else null,
                    highlight = downloadAgg.activeCount > 0,
                    accent = ext.accentPrimary
                ) {
                    haptics.tap()
                    shareCopyExpanded = false
                    ronnySheetOpen = false
                    openVaultScreen(downloadAgg.activeCount > 0)
                }

                if (hasDetectedMedia) {
                    MenuActionRow(
                        icon = RonnyIcons.Video,
                        label = "Page Media (${nonDrmMedia.size})",
                        trailingText = "Download / Play",
                        highlight = true,
                        accent = ext.accentPrimary
                    ) {
                        haptics.tap()
                        shareCopyExpanded = false
                        ronnySheetOpen = false
                        mediaSheetOpen = true
                    }
                } else if (!isHome) {
                    MenuActionRow(
                        icon = RonnyIcons.Video,
                        label = "Page Media",
                        trailingText = if (activeTab?.drmDetectedOnPage == true) "DRM Protected" else "None yet",
                        highlight = false,
                        accent = ext.accentPrimary
                    ) {
                        haptics.tap()
                        shareCopyExpanded = false
                        ronnySheetOpen = false
                        mediaSheetOpen = true
                    }
                }

                // Bookmarks + one-tap Bookmark This Page star
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    MenuActionRow(
                        icon = RonnyIcons.Bookmark,
                        label = "Bookmarks",
                        modifier = Modifier.weight(1f)
                    ) {
                        haptics.tap()
                        shareCopyExpanded = false
                        ronnySheetOpen = false
                        currentScreen = AppOverlayScreen.BOOKMARKS
                    }
                    if (!isHome) {
                        val saveShape = RoundedCornerShape(12.dp)
                        Row(
                            modifier = Modifier
                                .ronnyPressScale(0.94f)
                                .clip(saveShape)
                                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                                .ronnySpecularBorder(saveShape, width = 0.75.dp)
                                .clickable {
                                    haptics.tap()
                                    shareCopyExpanded = false
                                    ronnySheetOpen = false
                                    showBookmarkEditor = true
                                }
                                .padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                RonnyIcons.Star,
                                contentDescription = "Bookmark This Page",
                                tint = if (isBookmarked) Color(0xFFF59E0B) else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                if (isBookmarked) "Saved" else "Save",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }

                MenuActionRow(icon = RonnyIcons.History, label = "History") {
                    haptics.tap()
                    shareCopyExpanded = false
                    ronnySheetOpen = false
                    currentScreen = AppOverlayScreen.HISTORY
                }

                if (!isHome) {
                    MenuActionRow(icon = RonnyIcons.Search, label = "Find in Page") {
                        haptics.tap()
                        shareCopyExpanded = false
                        ronnySheetOpen = false
                        viewModel.toggleFindInPage(true)
                    }
                }

                MenuActionRow(icon = RonnyIcons.Settings, label = "Settings") {
                    haptics.tap()
                    shareCopyExpanded = false
                    ronnySheetOpen = false
                    currentScreen = AppOverlayScreen.SETTINGS
                }

                Spacer(Modifier.height(14.dp))
            }
        }
    }

    // Quick 10-Theme Picker Sheet from Ronny Button
    if (quickThemeSheetOpen) {
        ModalBottomSheet(
            onDismissRequest = { quickThemeSheetOpen = false },
            sheetMaxWidth = 480.dp,
            scrimColor = sheetScrim,
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
            contentColor = MaterialTheme.colorScheme.onSurface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .navigationBarsPadding()
            ) {
                Text(
                    "Choose Theme (10 Curated)",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    AppThemeId.entries.forEach { t ->
                        val selected = settings.themeId == t
                        val swatchShape = RoundedCornerShape(14.dp)
                        var swatchCx by remember { mutableStateOf(0f) }
                        var swatchCy by remember { mutableStateOf(0f) }
                        Column(
                            modifier = Modifier
                                .width(92.dp)
                                .onGloballyPositioned { coords ->
                                    val pos = coords.localToWindow(Offset.Zero)
                                    swatchCx = pos.x + coords.size.width / 2f
                                    swatchCy = pos.y + coords.size.height / 2f
                                }
                                .ronnyPressScale(0.94f)
                                .clip(swatchShape)
                                .background(Color(t.surfaceContainerHex))
                                .border(
                                    width = if (selected) 1.75.dp else 0.75.dp,
                                    color = if (selected) ext.accentPrimary else Color(t.outlineHex),
                                    shape = swatchShape
                                )
                                .clickable {
                                    haptics.tick()
                                    com.ronnyapps.ronnybrowser.ui.components.RonnyThemeRevealController.trigger(
                                        centerX = swatchCx,
                                        centerY = swatchCy,
                                        targetColor = Color(t.backgroundHex)
                                    )
                                    scope.launch { viewModel.settingsRepo.setThemeId(t) }
                                }
                                .padding(10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(Color(t.backgroundHex))
                                    .border(1.dp, Color(t.onBackgroundHex).copy(alpha = 0.25f), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                if (selected) {
                                    Icon(RonnyIcons.Check, null, tint = Color(t.onBackgroundHex), modifier = Modifier.size(16.dp))
                                }
                            }
                            Spacer(Modifier.height(6.dp))
                            Text(
                                t.displayName,
                                color = Color(t.onBackgroundHex),
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 2,
                                textAlign = TextAlign.Center,
                                lineHeight = 12.sp
                            )
                        }
                    }
                }
                Spacer(Modifier.height(20.dp))
            }
        }
    }

    // Vault Download Sheet (opened via inline video Download button, fullscreen overlay, R sheet, or Vault prompt!)
    if (mediaSheetOpen) {
        val ronnyApp = remember(context) { context.applicationContext as com.ronnyapps.ronnybrowser.RonnyBrowserApp }
        val availableTags by ronnyApp.database.tagDao().observeAllTags().collectAsState(initial = emptyList())
        MediaDownloadSheet(
            detectedMedia = activeTab?.detectedMedia.orEmpty(),
            drmDetectedOnPage = activeTab?.drmDetectedOnPage == true,
            vaultFolders = vaultFolders,
            availableTags = availableTags,
            showPublicDownloadsOption = settings.showPublicDownloadsInMenus,
            onDismiss = { mediaSheetOpen = false },
            onPlayInNativePlayer = { media, streamUrl ->
                haptics.tap()
                mediaSheetOpen = false
                PlayerActivity.launch(
                    context = context,
                    url = streamUrl,
                    title = media.title,
                    headers = media.headers,
                    pageUrl = media.pageUrl,
                    isHls = media.kind == MediaKind.HLS
                )
            },
            onStartDownload = { media, streamUrl, title, qLabel, folderId, estSize, durMs, initialTagIds ->
                haptics.confirm()
                ensureNotificationPermission()
                viewModel.downloadEngine.enqueue(
                    media = media,
                    overrideUrl = streamUrl,
                    customTitle = title,
                    qualityLabel = qLabel,
                    folderId = folderId,
                    estimatedSizeBytes = estSize,
                    durationMs = durMs,
                    initialTagIds = initialTagIds
                )
                mediaSheetOpen = false
                RonnyStatusPillController.show(
                    message = if (settings.multiThreadedDownloadingEnabled) {
                        "Saving to Vault • ${settings.downloadThreadCount} Threads"
                    } else {
                        "Saving to Vault • Single Stream"
                    },
                    icon = RonnyIcons.Download,
                    tone = StatusPillTone.ACCENT
                )
            }
        )
    }

    val currentTabForBookmark = activeTab
    if (showBookmarkEditor && currentTabForBookmark != null && !isHome) {
        val existing = bookmarks.firstOrNull { it.url == currentTabForBookmark.url }
        BookmarkEditDialog(
            initial = existing ?: BookmarkEntity(
                title = currentTabForBookmark.title,
                url = currentTabForBookmark.url,
                folder = "Favorites",
                isSpeedDial = false
            ),
            onDismiss = { showBookmarkEditor = false },
            onSave = { t, u, f, pin ->
                haptics.confirm()
                viewModel.saveBookmark(existing?.id ?: 0L, t, u, f, pin)
                showBookmarkEditor = false
                RonnyStatusPillController.show("Bookmark saved", RonnyIcons.Bookmark, StatusPillTone.SUCCESS)
            },
            onDelete = existing?.let { ex ->
                { viewModel.deleteBookmark(ex); showBookmarkEditor = false }
            }
        )
    }

    // Long-press context sheets (Links, Images, Videos)
    when (val target = longPressTarget) {
        is WebLongPressTarget.Link -> {
            ModalBottomSheet(
                onDismissRequest = { viewModel.clearLongPressTarget() },
                sheetMaxWidth = 480.dp,
                scrimColor = sheetScrim,
                containerColor = MaterialTheme.colorScheme.surfaceContainer,
                contentColor = MaterialTheme.colorScheme.onSurface
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp)
                        .navigationBarsPadding()
                ) {
                    Text(
                        SmartUrlUtils.extractHost(target.url).ifBlank { "Link" },
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        target.url,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(10.dp))
                    HorizontalDivider(color = ext.borderSubtle)
                    Spacer(Modifier.height(6.dp))
                    MenuActionRow(
                        icon = RonnyIcons.Plus,
                        label = "Open in New Tab",
                        accent = accent,
                        onClick = {
                            haptics.tap()
                            val url = target.url
                            viewModel.clearLongPressTarget()
                            viewModel.openNewTab(url = url, isIncognito = isIncognito, switchToIt = true)
                        }
                    )
                    MenuActionRow(
                        icon = RonnyIcons.Monitor,
                        label = "Open in Background Tab",
                        accent = accent,
                        highlight = true,
                        onClick = {
                            haptics.tap()
                            val url = target.url
                            viewModel.clearLongPressTarget()
                            viewModel.openInBackgroundTab(url)
                        }
                    )
                    MenuActionRow(
                        icon = RonnyIcons.Copy,
                        label = "Copy Link",
                        onClick = {
                            haptics.confirm()
                            val url = target.url
                            viewModel.clearLongPressTarget()
                            copyToClipboard("Link", url, "Link copied")
                        }
                    )
                    MenuActionRow(
                        icon = RonnyIcons.Download,
                        label = "Download Link",
                        onClick = {
                            haptics.confirm()
                            ensureNotificationPermission()
                            val url = target.url
                            viewModel.clearLongPressTarget()
                            viewModel.startDirectUrlDownload(url)
                        }
                    )
                    if (!target.imageUrl.isNullOrBlank() && target.imageUrl.startsWith("http")) {
                        MenuActionRow(
                            icon = RonnyIcons.Download,
                            label = "Save Image to Vault",
                            onClick = {
                                haptics.confirm()
                                ensureNotificationPermission()
                                val img = target.imageUrl
                                viewModel.clearLongPressTarget()
                                viewModel.startDirectUrlDownload(img, mimeHint = "image/jpeg")
                            }
                        )
                    }
                    MenuActionRow(
                        icon = RonnyIcons.Share,
                        label = "Share Link",
                        onClick = {
                            haptics.tap()
                            val url = target.url
                            viewModel.clearLongPressTarget()
                            shareLink(url)
                        }
                    )
                    Spacer(Modifier.height(14.dp))
                }
            }
        }

        is WebLongPressTarget.Image -> {
            ModalBottomSheet(
                onDismissRequest = { viewModel.clearLongPressTarget() },
                sheetMaxWidth = 480.dp,
                scrimColor = sheetScrim,
                containerColor = MaterialTheme.colorScheme.surfaceContainer,
                contentColor = MaterialTheme.colorScheme.onSurface
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp)
                        .navigationBarsPadding()
                ) {
                    Text(
                        "Image",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        target.imageUrl,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(10.dp))
                    HorizontalDivider(color = ext.borderSubtle)
                    Spacer(Modifier.height(6.dp))
                    MenuActionRow(
                        icon = RonnyIcons.Download,
                        label = "Save Image to Vault",
                        highlight = true,
                        accent = accent,
                        onClick = {
                            haptics.confirm()
                            ensureNotificationPermission()
                            val img = target.imageUrl
                            viewModel.clearLongPressTarget()
                            viewModel.startDirectUrlDownload(img, mimeHint = "image/jpeg")
                        }
                    )
                    MenuActionRow(
                        icon = RonnyIcons.Copy,
                        label = "Copy Image Link",
                        onClick = {
                            haptics.confirm()
                            val img = target.imageUrl
                            viewModel.clearLongPressTarget()
                            copyToClipboard("Image URL", img, "Image link copied")
                        }
                    )
                    MenuActionRow(
                        icon = RonnyIcons.Share,
                        label = "Share Image",
                        onClick = {
                            haptics.tap()
                            val img = target.imageUrl
                            viewModel.clearLongPressTarget()
                            shareLink(img)
                        }
                    )
                    Spacer(Modifier.height(14.dp))
                }
            }
        }

        is WebLongPressTarget.Video -> {
            val details = buildList {
                if (target.width > 0 && target.height > 0) add("${target.width}×${target.height}")
                if (target.durationMs > 0L) {
                    val secs = target.durationMs / 1000L
                    add(String.format("%d:%02d", secs / 60L, secs % 60L))
                }
            }.joinToString(" • ")

            ModalBottomSheet(
                onDismissRequest = { viewModel.clearLongPressTarget() },
                sheetMaxWidth = 480.dp,
                scrimColor = sheetScrim,
                containerColor = MaterialTheme.colorScheme.surfaceContainer,
                contentColor = MaterialTheme.colorScheme.onSurface
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                        .navigationBarsPadding(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(accent.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(RonnyIcons.Video, null, tint = accent, modifier = Modifier.size(21.dp))
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                "Download this video?",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                details.ifBlank { activeHost.ifBlank { "Detected video" } },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    haptics.tap()
                                    viewModel.clearLongPressTarget()
                                }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    "Cancel",
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                        Surface(
                            color = accent,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp)
                                .ronnyPressScale(0.96f)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    haptics.confirm()
                                    ensureNotificationPermission()
                                    viewModel.ensureDetectedMediaForVideo(target)
                                    viewModel.clearLongPressTarget()
                                    mediaSheetOpen = true
                                }
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(RonnyIcons.Download, null, tint = onAccent, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Download", fontWeight = FontWeight.Bold, color = onAccent)
                            }
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                }
            }
        }

        null -> Unit
    }

    // Website Camera / Microphone / Protected Media Permission Dialog
    pendingWebPermission?.let { req ->
        val labels = req.resources.map { res ->
            when (res) {
                PermissionRequest.RESOURCE_VIDEO_CAPTURE -> "Camera"
                PermissionRequest.RESOURCE_AUDIO_CAPTURE -> "Microphone"
                PermissionRequest.RESOURCE_PROTECTED_MEDIA_ID -> "Protected Media ID"
                PermissionRequest.RESOURCE_MIDI_SYSEX -> "MIDI Devices"
                else -> res.substringAfterLast('.')
            }
        }.distinct().joinToString(", ")

        AlertDialog(
            onDismissRequest = { viewModel.resolvePendingWebPermission(false) },
            icon = { Icon(RonnyIcons.Shield, null, tint = accent) },
            title = { Text("Permission Request", fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "${req.origin.ifBlank { "This website" }} wants to use your $labels.",
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        haptics.confirm()
                        val needed = buildList {
                            if (req.resources.contains(PermissionRequest.RESOURCE_VIDEO_CAPTURE) &&
                                ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED
                            ) add(Manifest.permission.CAMERA)
                            if (req.resources.contains(PermissionRequest.RESOURCE_AUDIO_CAPTURE) &&
                                ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED
                            ) add(Manifest.permission.RECORD_AUDIO)
                        }
                        if (needed.isNotEmpty()) {
                            webRuntimePermLauncher.launch(needed.toTypedArray())
                        } else {
                            viewModel.resolvePendingWebPermission(true)
                        }
                    }
                ) {
                    Text("Allow", fontWeight = FontWeight.Bold, color = accent)
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    haptics.tap()
                    viewModel.resolvePendingWebPermission(false)
                }) {
                    Text("Deny")
                }
            }
        )
    }

    // Website Geolocation Permission Dialog
    pendingGeolocation?.let { req ->
        AlertDialog(
            onDismissRequest = { viewModel.resolvePendingGeolocation(false) },
            icon = { Icon(RonnyIcons.Shield, null, tint = accent) },
            title = { Text("Location Request", fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "${req.origin.ifBlank { "This website" }} wants to access your device location.",
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        haptics.confirm()
                        val fineGranted = ContextCompat.checkSelfPermission(
                            context, Manifest.permission.ACCESS_FINE_LOCATION
                        ) == PackageManager.PERMISSION_GRANTED
                        val coarseGranted = ContextCompat.checkSelfPermission(
                            context, Manifest.permission.ACCESS_COARSE_LOCATION
                        ) == PackageManager.PERMISSION_GRANTED
                        if (!fineGranted && !coarseGranted) {
                            geoRuntimePermLauncher.launch(
                                arrayOf(
                                    Manifest.permission.ACCESS_FINE_LOCATION,
                                    Manifest.permission.ACCESS_COARSE_LOCATION
                                )
                            )
                        } else {
                            viewModel.resolvePendingGeolocation(true)
                        }
                    }
                ) {
                    Text("Allow", fontWeight = FontWeight.Bold, color = accent)
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    haptics.tap()
                    viewModel.resolvePendingGeolocation(false)
                }) {
                    Text("Deny")
                }
            }
        )
    }
}

@Composable
private fun RonnyHeroButton(
    activeDownloadCount: Int,
    downloadProgress: Float,
    hasDetectedMedia: Boolean,
    accent: Color,
    onAccent: Color,
    onClick: () -> Unit
) {
    val animProgress by animateFloatAsState(
        targetValue = downloadProgress.coerceIn(0f, 1f),
        animationSpec = RonnyMotion.weightedFloat(),
        label = "r_progress"
    )

    Box(
        modifier = Modifier.size(54.dp),
        contentAlignment = Alignment.Center
    ) {
        if (activeDownloadCount > 0) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val stroke = 2.6.dp.toPx()
                drawArc(
                    color = accent.copy(alpha = 0.22f),
                    startAngle = 0f,
                    sweepAngle = 360f,
                    useCenter = false,
                    topLeft = Offset(stroke / 2f, stroke / 2f),
                    size = Size(size.width - stroke, size.height - stroke),
                    style = Stroke(width = stroke)
                )
                drawArc(
                    color = accent,
                    startAngle = -90f,
                    sweepAngle = (animProgress * 360f).coerceAtLeast(24f),
                    useCenter = false,
                    topLeft = Offset(stroke / 2f, stroke / 2f),
                    size = Size(size.width - stroke, size.height - stroke),
                    style = Stroke(width = stroke, cap = StrokeCap.Round)
                )
            }
        }

        Surface(
            color = accent,
            shape = CircleShape,
            shadowElevation = 4.dp,
            modifier = Modifier
                .size(44.dp)
                .ronnyPressScale()
                .clip(CircleShape)
                .clickable(onClick = onClick)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    painter = painterResource(id = R.drawable.ic_ronny_r_button),
                    contentDescription = "Ronny Control Center",
                    tint = onAccent,
                    modifier = Modifier.size(23.dp)
                )
            }
        }

        // Subtle accent corner indicator dot when downloadable media exists on the active page
        if (hasDetectedMedia) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = (-3).dp, y = 3.dp)
                    .size(11.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surface)
                    .padding(1.5.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF10B981))
            )
        }
    }
}

@Composable
private fun QuickToggleTile(
    icon: ImageVector,
    label: String,
    active: Boolean,
    accent: Color,
    staggerIndex: Int = 0,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val revealAlpha = remember { Animatable(0f) }
    val revealShift = remember { Animatable(16f) }

    LaunchedEffect(Unit) {
        delay(staggerIndex * 38L)
        launch { revealAlpha.animateTo(1f, RonnyMotion.SmoothEase) }
        launch { revealShift.animateTo(0f, RonnyMotion.impactFloat()) }
    }

    Column(
        modifier = modifier
            .graphicsLayer {
                alpha = revealAlpha.value
                translationY = revealShift.value
            }
            .ronnyPressScale()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp, horizontal = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(46.dp)
                .clip(CircleShape)
                .background(
                    if (active) accent.copy(alpha = 0.20f)
                    else MaterialTheme.colorScheme.surfaceContainerHigh
                )
                .then(
                    if (active) Modifier.border(1.2.dp, accent, CircleShape)
                    else Modifier.ronnySpecularBorder(CircleShape, width = 0.75.dp)
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                icon,
                label,
                tint = if (active) accent else MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(20.dp)
            )
        }
        Spacer(Modifier.height(5.dp))
        Text(
            label,
            style = MaterialTheme.typography.labelSmall,
            color = if (active) accent else MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun MenuActionRow(
    icon: ImageVector,
    label: String,
    modifier: Modifier = Modifier,
    trailingText: String? = null,
    highlight: Boolean = false,
    accent: Color = MaterialTheme.colorScheme.primary,
    onClick: () -> Unit
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .ronnyPressScale(0.97f)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Icon(
            icon,
            label,
            tint = if (highlight) accent else MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.size(20.dp)
        )
        Text(
            label,
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = if (highlight) FontWeight.SemiBold else FontWeight.Medium,
            color = if (highlight) accent else MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f)
        )
        if (!trailingText.isNullOrBlank()) {
            Text(
                trailingText,
                style = MaterialTheme.typography.labelSmall,
                color = if (highlight) accent else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(if (highlight) accent.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceContainerHigh)
                    .padding(horizontal = 8.dp, vertical = 3.dp)
            )
        }
    }
}

@Composable
private fun DownloadsDockButton(
    activeCount: Int,
    progress: Float,
    ink: Color,
    accent: Color,
    enabled: Boolean,
    onClick: () -> Unit
) {
    IconButton(
        onClick = onClick,
        enabled = enabled
    ) {
        if (activeCount > 0) {
            DownloadPieProgress(
                progress = progress,
                accentColor = accent,
                size = 30.dp,
                trackAlpha = 0.22f,
                fillAlpha = 0.90f
            ) {
                Icon(
                    RonnyIcons.Download,
                    contentDescription = "Downloads & Private Vault",
                    tint = contrastInkFor(accent),
                    modifier = Modifier.size(14.dp)
                )
            }
        } else {
            Icon(
                RonnyIcons.Download,
                contentDescription = "Downloads & Private Vault",
                tint = ink,
                modifier = Modifier.size(21.dp)
            )
        }
    }
}

@Composable
private fun TabsBadgeButton(
    count: Int,
    ink: Color,
    accent: Color,
    onClick: () -> Unit
) {
    IconButton(onClick = onClick) {
        Box(
            modifier = Modifier
                .size(23.dp)
                .clip(RoundedCornerShape(6.dp))
                .border(1.75.dp, accent, RoundedCornerShape(6.dp)),
            contentAlignment = Alignment.Center
        ) {
            RollingNumberText(
                text = if (count > 99) "99" else "$count",
                fontSize = 11.sp,
                fontWeight = FontWeight.ExtraBold,
                color = ink
            )
        }
    }
}

@Composable
private fun WebViewContainerWithRefresh(
    tabId: String,
    isLoading: Boolean,
    accentArgb: Int,
    surfaceArgb: Int,
    viewModel: BrowserViewModel
) {
    fun attachLongPress(wv: android.webkit.WebView, currentTabId: String) {
        val lastTouch = FloatArray(2)
        wv.setOnTouchListener { _, ev ->
            if (ev.action == MotionEvent.ACTION_DOWN) {
                lastTouch[0] = ev.x
                lastTouch[1] = ev.y
            }
            false
        }
        wv.setOnLongClickListener {
            viewModel.onWebViewLongPress(currentTabId, wv, lastTouch[0], lastTouch[1])
        }
    }

    AndroidView(
        factory = { ctx ->
            SwipeRefreshLayout(ctx).apply {
                setColorSchemeColors(accentArgb)
                setProgressBackgroundColorSchemeColor(surfaceArgb)
                setOnRefreshListener { viewModel.reloadForce() }
                val wv = viewModel.getOrCreateWebView(tabId)
                (wv.parent as? ViewGroup)?.removeView(wv)
                attachLongPress(wv, tabId)
                addView(
                    wv,
                    ViewGroup.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT
                    )
                )
                setOnChildScrollUpCallback { _, _ -> wv.canScrollVertically(-1) }
                tag = tabId
            }
        },
        update = { swipe ->
            swipe.setColorSchemeColors(accentArgb)
            swipe.setProgressBackgroundColorSchemeColor(surfaceArgb)
            if (swipe.tag != tabId) {
                swipe.removeAllViews()
                val wv = viewModel.getOrCreateWebView(tabId)
                (wv.parent as? ViewGroup)?.removeView(wv)
                attachLongPress(wv, tabId)
                swipe.addView(
                    wv,
                    ViewGroup.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT
                    )
                )
                swipe.setOnChildScrollUpCallback { _, _ -> wv.canScrollVertically(-1) }
                swipe.tag = tabId
            }
            if (!isLoading && swipe.isRefreshing) {
                swipe.isRefreshing = false
            }
        },
        modifier = Modifier.fillMaxSize()
    )
}

@Composable
private fun OmniboxSearchOverlay(
    initialText: String,
    accent: Color,
    suggestions: List<OmniboxSuggestion>,
    onQueryChange: (String) -> Unit,
    onSubmit: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val haptics = LocalRonnyHaptics.current
    var text by remember {
        mutableStateOf(
            TextFieldValue(
                text = initialText,
                selection = TextRange(0, initialText.length)
            )
        )
    }
    val focusRequester = remember { FocusRequester() }
    val clipText = remember(context) {
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        cm.primaryClip?.getItemAt(0)?.coerceToText(context)?.toString()?.trim().orEmpty()
    }

    LaunchedEffect(Unit) {
        runCatching { focusRequester.requestFocus() }
        delay(35L)
        text = text.copy(selection = TextRange(0, text.text.length))
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .imePadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            IconButton(onClick = onDismiss) {
                Icon(RonnyIcons.ArrowLeft, "Close", tint = MaterialTheme.colorScheme.onBackground, modifier = Modifier.size(22.dp))
            }
            Row(
                modifier = Modifier
                    .weight(1f)
                    .height(46.dp)
                    .clip(RoundedCornerShape(23.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainer)
                    .border(1.5.dp, accent, RoundedCornerShape(23.dp))
                    .padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                BasicTextField(
                    value = text,
                    onValueChange = { updated ->
                        val prevText = text.text
                        text = updated
                        if (updated.text != prevText) {
                            onQueryChange(updated.text)
                        }
                    },
                    singleLine = true,
                    textStyle = TextStyle(color = MaterialTheme.colorScheme.onSurface, fontSize = 15.sp),
                    cursorBrush = SolidColor(accent),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                    keyboardActions = KeyboardActions(onGo = { if (text.text.isNotBlank()) onSubmit(text.text) }),
                    decorationBox = { inner ->
                        if (text.text.isEmpty()) {
                            Text("Search Google or type URL...", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 15.sp)
                        }
                        inner()
                    },
                    modifier = Modifier.weight(1f).focusRequester(focusRequester)
                )
                if (text.text.isNotEmpty()) {
                    IconButton(
                        onClick = {
                            text = TextFieldValue("")
                            onQueryChange("")
                        },
                        modifier = Modifier.size(28.dp)
                    ) {
                        Icon(RonnyIcons.Close, "Clear", tint = MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }

        // Crisp inline Copy & Paste quick-action pills right on the top bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val pillShape = RoundedCornerShape(999.dp)
            if (text.text.isNotBlank()) {
                Row(
                    modifier = Modifier
                        .ronnyPressScale(0.94f)
                        .clip(pillShape)
                        .background(MaterialTheme.colorScheme.surfaceContainer)
                        .ronnySpecularBorder(pillShape, width = 0.75.dp)
                        .clickable {
                            haptics.confirm()
                            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            cm.setPrimaryClip(ClipData.newPlainText("URL", text.text))
                            RonnyStatusPillController.show("URL copied", RonnyIcons.Copy, StatusPillTone.ACCENT)
                        }
                        .padding(horizontal = 12.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(RonnyIcons.Copy, null, tint = accent, modifier = Modifier.size(14.dp))
                    Text("Copy", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
                }
            }
            if (clipText.isNotBlank()) {
                Row(
                    modifier = Modifier
                        .ronnyPressScale(0.94f)
                        .clip(pillShape)
                        .background(MaterialTheme.colorScheme.surfaceContainer)
                        .ronnySpecularBorder(pillShape, width = 0.75.dp)
                        .clickable {
                            haptics.tap()
                            text = TextFieldValue(clipText, TextRange(clipText.length))
                            onQueryChange(clipText)
                        }
                        .padding(horizontal = 12.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(RonnyIcons.Clipboard, null, tint = accent, modifier = Modifier.size(14.dp))
                    Text("Paste", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
                }
                Row(
                    modifier = Modifier
                        .ronnyPressScale(0.94f)
                        .clip(pillShape)
                        .background(accent.copy(alpha = 0.16f))
                        .ronnySpecularBorder(pillShape, width = 0.75.dp, accentGlow = accent.copy(alpha = 0.4f))
                        .clickable {
                            haptics.tap()
                            onSubmit(clipText)
                        }
                        .padding(horizontal = 12.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(RonnyIcons.ArrowRight, null, tint = accent, modifier = Modifier.size(14.dp))
                    Text("Paste & Go", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, color = accent)
                }
            }
        }

        LazyColumn(modifier = Modifier.fillMaxWidth()) {
            if (text.text.isNotBlank()) {
                item(key = "go_query") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSubmit(text.text) }
                            .padding(horizontal = 20.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(RonnyIcons.Search, null, tint = accent, modifier = Modifier.size(19.dp))
                        Text(
                            "Search Google / Go to \"${text.text}\"",
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onBackground,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
            items(suggestions) { sug ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onSubmit(sug.url) }
                        .padding(horizontal = 20.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        if (sug.isBookmark) RonnyIcons.Bookmark else RonnyIcons.History,
                        null,
                        tint = if (sug.isBookmark) Color(0xFFF59E0B) else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(19.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            sug.title,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            sug.url,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}
