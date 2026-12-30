package com.ronnyapps.ronnybrowser.ui.screens

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.view.ViewGroup
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DesktopWindows
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.FindInPage
import androidx.compose.material.icons.rounded.FolderSpecial
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout
import com.ronnyapps.ronnybrowser.browser.BrowserViewModel
import com.ronnyapps.ronnybrowser.core.SmartUrlUtils
import com.ronnyapps.ronnybrowser.player.PlayerActivity
import com.ronnyapps.ronnybrowser.player.WebFullscreenOverlay
import com.ronnyapps.ronnybrowser.ui.components.MediaDownloadSheet
import com.ronnyapps.ronnybrowser.ui.theme.LocalRonnyColors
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
    onConsumeVaultTrigger: () -> Unit
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val ext = LocalRonnyColors.current
    val scope = rememberCoroutineScope()

    val tabs by viewModel.tabs.collectAsState()
    val activeTabId by viewModel.activeTabId.collectAsState()
    val activeTab = remember(tabs, activeTabId) {
        tabs.firstOrNull { it.id == activeTabId } ?: tabs.firstOrNull()
    }
    val settings by viewModel.settings.collectAsState()
    val bookmarks by viewModel.bookmarks.collectAsState()
    val speedDial by viewModel.speedDial.collectAsState()
    val bookmarkFolders by viewModel.bookmarkFolders.collectAsState()
    val history by viewModel.history.collectAsState()
    val vaultFolders by viewModel.vaultFolders.collectAsState()
    val suggestions by viewModel.suggestions.collectAsState()
    val bottomBarVisible by viewModel.bottomBarVisible.collectAsState()
    val findState by viewModel.findState.collectAsState()
    val fullscreenView by viewModel.fullscreenCustomView.collectAsState()
    val downloadAgg by viewModel.downloadEngine.aggregateProgress.collectAsState()

    var currentScreen by remember { mutableStateOf(AppOverlayScreen.BROWSER) }
    var vaultInitialQueue by remember { mutableStateOf(false) }
    var omniboxFocused by remember { mutableStateOf(false) }
    var omniboxInput by remember { mutableStateOf("") }
    var overflowMenuOpen by remember { mutableStateOf(false) }
    var mediaSheetOpen by remember { mutableStateOf(false) }
    var mediaPillCollapsed by remember { mutableStateOf(false) }
    var showBookmarkEditor by remember { mutableStateOf(false) }

    val activeUrl = activeTab?.url ?: SmartUrlUtils.HOME_URL
    val isHome = SmartUrlUtils.isHomeUrl(activeUrl)
    val isIncognito = activeTab?.isIncognito == true
    val accent = if (isIncognito) ext.incognitoAccent else ext.accentPrimary
    val isBookmarked = remember(bookmarks, activeUrl) {
        !isHome && bookmarks.any { it.url == activeUrl }
    }
    val activeHost = remember(activeUrl) { SmartUrlUtils.extractHost(activeUrl) }
    val siteAdBlockEnabled = remember(settings, activeHost) {
        settings.adBlockEnabled && (activeHost.isBlank() || activeHost !in settings.adBlockWhitelistedHosts)
    }

    val notifPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
        onResult = { }
    )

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

    LaunchedEffect(openVaultTrigger) {
        if (openVaultTrigger) {
            vaultInitialQueue = downloadAgg.activeCount > 0
            currentScreen = AppOverlayScreen.VAULT
            onConsumeVaultTrigger()
        }
    }

    LaunchedEffect(activeTab?.id, activeTab?.detectedMedia?.size) {
        mediaPillCollapsed = false
    }

    BackHandler(enabled = true) {
        when {
            fullscreenView != null -> viewModel.exitFullscreenCustomView()
            omniboxFocused -> {
                omniboxFocused = false
                viewModel.clearSuggestions()
            }
            mediaSheetOpen -> mediaSheetOpen = false
            overflowMenuOpen -> overflowMenuOpen = false
            findState.active -> viewModel.toggleFindInPage(false)
            currentScreen != AppOverlayScreen.BROWSER -> currentScreen = AppOverlayScreen.BROWSER
            else -> {
                viewModel.goBack()
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        when (currentScreen) {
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

            AppOverlayScreen.VAULT -> VaultDownloadsScreen(
                showPublicDownloadsInMenus = settings.showPublicDownloadsInMenus,
                initialTabQueue = vaultInitialQueue,
                onBack = { currentScreen = AppOverlayScreen.BROWSER }
            )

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
                onDeleteItem = { viewModel.browserRepo.let { repo -> scope.launch { repo.deleteHistoryEntry(it) } } },
                onClearAll = { clearCache -> viewModel.clearAllBrowserData(true, clearCache) }
            )

            AppOverlayScreen.SETTINGS -> SettingsScreen(
                settings = settings,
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

                    Column(modifier = Modifier.fillMaxSize()) {
                        // Top Omnibox / Tablet Integrated Toolbar
                        if (!isHome || isTablet || isIncognito) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(if (isIncognito) ext.incognitoBg else MaterialTheme.colorScheme.surface)
                                    .statusBarsPadding()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    if (isTablet) {
                                        IconButton(
                                            onClick = { viewModel.goBack() },
                                            enabled = activeTab?.canGoBack == true || !isHome
                                        ) {
                                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back")
                                        }
                                        IconButton(
                                            onClick = { viewModel.goForward() },
                                            enabled = activeTab?.canGoForward == true
                                        ) {
                                            Icon(Icons.AutoMirrored.Rounded.ArrowForward, "Forward")
                                        }
                                        IconButton(onClick = { viewModel.goHome() }) {
                                            Icon(Icons.Rounded.Home, "Home")
                                        }
                                    }

                                    // Omnibox Pill
                                    Row(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(44.dp)
                                            .clip(RoundedCornerShape(22.dp))
                                            .background(ext.surfacePill)
                                            .border(
                                                width = 1.dp,
                                                color = if (isIncognito) accent.copy(alpha = 0.4f) else ext.borderSubtle,
                                                shape = RoundedCornerShape(22.dp)
                                            )
                                            .clickable {
                                                omniboxInput = if (isHome) "" else activeUrl
                                                omniboxFocused = true
                                                viewModel.querySuggestions(omniboxInput)
                                            }
                                            .padding(horizontal = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        // Shield / Lock / Incognito indicator
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = when {
                                                    isIncognito -> Icons.Rounded.VisibilityOff
                                                    siteAdBlockEnabled -> Icons.Rounded.Shield
                                                    SmartUrlUtils.isSecure(activeUrl) -> Icons.Rounded.Lock
                                                    else -> Icons.Rounded.Search
                                                },
                                                contentDescription = null,
                                                tint = if (siteAdBlockEnabled || isIncognito) accent else MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                        Spacer(Modifier.width(8.dp))
                                        Text(
                                            text = if (isHome) "Search Google or enter URL"
                                            else SmartUrlUtils.extractDisplayUrl(activeUrl).ifBlank { activeUrl },
                                            color = if (isHome) MaterialTheme.colorScheme.onSurfaceVariant
                                            else MaterialTheme.colorScheme.onSurface,
                                            fontSize = 14.sp,
                                            fontWeight = if (isHome) FontWeight.Normal else FontWeight.Medium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        if ((activeTab?.blockedCount ?: 0) > 0 && siteAdBlockEnabled) {
                                            Text(
                                                "${activeTab?.blockedCount}",
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = accent,
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(8.dp))
                                                    .background(accent.copy(alpha = 0.16f))
                                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                            Spacer(Modifier.width(4.dp))
                                        }
                                        if (!isHome) {
                                            IconButton(
                                                onClick = {
                                                    viewModel.toggleBookmarkForActiveTab()
                                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                },
                                                modifier = Modifier.size(30.dp)
                                            ) {
                                                Icon(
                                                    if (isBookmarked) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                                                    contentDescription = "Bookmark",
                                                    tint = if (isBookmarked) Color(0xFFFBBF24) else MaterialTheme.colorScheme.onSurfaceVariant,
                                                    modifier = Modifier.size(19.dp)
                                                )
                                            }
                                            IconButton(
                                                onClick = { viewModel.reloadOrStop() },
                                                modifier = Modifier.size(30.dp)
                                            ) {
                                                Icon(
                                                    if (activeTab?.isLoading == true) Icons.Rounded.Close else Icons.Rounded.Refresh,
                                                    contentDescription = "Reload",
                                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }
                                    }

                                    if (isTablet) {
                                        TabsBadgeButton(
                                            count = tabs.size,
                                            accent = accent,
                                            onClick = { currentScreen = AppOverlayScreen.TABS }
                                        )
                                        VaultProgressButton(
                                            activeCount = downloadAgg.activeCount,
                                            progress = downloadAgg.averageProgress,
                                            accent = accent,
                                            onClick = {
                                                vaultInitialQueue = downloadAgg.activeCount > 0
                                                currentScreen = AppOverlayScreen.VAULT
                                            }
                                        )
                                        IconButton(onClick = { overflowMenuOpen = true }) {
                                            Icon(Icons.Rounded.MoreVert, "Menu")
                                        }
                                    }
                                }

                                // Smooth Progress Bar
                                if (activeTab?.isLoading == true) {
                                    LinearProgressIndicator(
                                        progress = { (activeTab.progress / 100f).coerceIn(0.05f, 1f) },
                                        color = accent,
                                        trackColor = Color.Transparent,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(2.5.dp)
                                    )
                                }

                                // Find in Page slide-down bar
                                AnimatedVisibility(visible = findState.active) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .background(ext.surfaceElevated)
                                            .padding(horizontal = 12.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(Icons.Rounded.FindInPage, null, tint = accent, modifier = Modifier.size(18.dp))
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
                                        IconButton(onClick = { viewModel.findNext(false) }, modifier = Modifier.size(30.dp)) {
                                            Icon(Icons.Rounded.KeyboardArrowUp, "Previous")
                                        }
                                        IconButton(onClick = { viewModel.findNext(true) }, modifier = Modifier.size(30.dp)) {
                                            Icon(Icons.Rounded.KeyboardArrowDown, "Next")
                                        }
                                        IconButton(onClick = { viewModel.toggleFindInPage(false) }, modifier = Modifier.size(30.dp)) {
                                            Icon(Icons.Rounded.Close, "Close")
                                        }
                                    }
                                }
                            }
                        }

                        // Content Area: Home Page OR Live WebView with Pull-to-Refresh
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .then(if (isHome && !isTablet && !isIncognito) Modifier.statusBarsPadding() else Modifier)
                        ) {
                            AnimatedContent(
                                targetState = Triple(activeTab?.id.orEmpty(), isHome, isIncognito),
                                transitionSpec = { fadeIn() togetherWith fadeOut() },
                                label = "browser_content"
                            ) { (tabId, home, incognito) ->
                                if (home || tabId.isBlank()) {
                                    HomePage(
                                        isIncognito = incognito,
                                        speedDial = speedDial,
                                        adBlockEnabled = settings.adBlockEnabled,
                                        onFocusSearch = {
                                            omniboxInput = ""
                                            omniboxFocused = true
                                        },
                                        onOpenUrl = { viewModel.navigate(it) },
                                        onOpenVault = {
                                            vaultInitialQueue = false
                                            currentScreen = AppOverlayScreen.VAULT
                                        },
                                        onOpenBookmarks = { currentScreen = AppOverlayScreen.BOOKMARKS },
                                        onOpenHistory = { currentScreen = AppOverlayScreen.HISTORY },
                                        onOpenNewPrivateTab = { viewModel.openNewTab(isIncognito = true) },
                                        onSaveBookmark = { id, t, u, f, p -> viewModel.saveBookmark(id, t, u, f, p) },
                                        onDeleteBookmark = { viewModel.deleteBookmark(it) }
                                    )
                                } else {
                                    WebViewContainerWithRefresh(
                                        tabId = tabId,
                                        isLoading = activeTab?.isLoading == true,
                                        viewModel = viewModel
                                    )
                                }
                            }

                            // Floating Aloha-Style Media Toolbar Pill
                            val detected = activeTab?.detectedMedia.orEmpty()
                            val showMediaPill = !isHome &&
                                activeTab?.mediaBarDismissed != true &&
                                (detected.isNotEmpty() || activeTab?.drmDetectedOnPage == true)

                            androidx.compose.animation.AnimatedVisibility(
                                visible = showMediaPill,
                                enter = slideInVertically(
                                    initialOffsetY = { it },
                                    animationSpec = spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMedium)
                                ) + scaleIn(initialScale = 0.88f) + fadeIn(),
                                exit = slideOutVertically(targetOffsetY = { it }) + scaleOut() + fadeOut(),
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .padding(
                                        end = 14.dp,
                                        bottom = if (!isTablet && bottomBarVisible) 76.dp else 20.dp
                                    )
                            ) {
                                val nonDrm = detected.filter { !it.isDrmProtected }
                                if (mediaPillCollapsed) {
                                    Box(
                                        modifier = Modifier
                                            .size(48.dp)
                                            .clip(CircleShape)
                                            .background(ext.surfaceElevated)
                                            .border(1.5.dp, accent, CircleShape)
                                            .clickable { mediaPillCollapsed = false },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(Icons.Rounded.Download, "Show Media Bar", tint = accent, modifier = Modifier.size(22.dp))
                                        if (nonDrm.isNotEmpty()) {
                                            Box(
                                                modifier = Modifier
                                                    .align(Alignment.TopEnd)
                                                    .padding(4.dp)
                                                    .size(16.dp)
                                                    .clip(CircleShape)
                                                    .background(accent),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(
                                                    "${nonDrm.size}",
                                                    fontSize = 9.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = Color(0xFF04070E)
                                                )
                                            }
                                        }
                                    }
                                } else {
                                    Row(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(28.dp))
                                            .background(ext.surfaceElevated.copy(alpha = 0.96f))
                                            .border(
                                                width = 1.2.dp,
                                                color = if (nonDrm.isNotEmpty()) accent.copy(alpha = 0.6f) else ext.borderSubtle,
                                                shape = RoundedCornerShape(28.dp)
                                            )
                                            .padding(horizontal = 8.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        if (nonDrm.isNotEmpty()) {
                                            // Play in built-in Media3 player
                                            Row(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(20.dp))
                                                    .background(ext.surfacePill)
                                                    .clickable {
                                                        val first = nonDrm.first()
                                                        PlayerActivity.launch(
                                                            context = context,
                                                            url = first.url,
                                                            title = first.title,
                                                            headers = first.headers,
                                                            pageUrl = first.pageUrl,
                                                            isHls = first.kind == com.ronnyapps.ronnybrowser.media.MediaKind.HLS
                                                        )
                                                    }
                                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Icon(Icons.Rounded.PlayArrow, null, tint = accent, modifier = Modifier.size(18.dp))
                                                Text("Play", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                                            }

                                            // Download button with count badge
                                            Row(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(20.dp))
                                                    .background(accent)
                                                    .clickable {
                                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                        mediaSheetOpen = true
                                                    }
                                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                                            ) {
                                                Icon(Icons.Rounded.Download, null, tint = Color(0xFF050A14), modifier = Modifier.size(18.dp))
                                                Text(
                                                    if (nonDrm.size > 1) "Download (${nonDrm.size})" else "Download",
                                                    fontSize = 13.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = Color(0xFF050A14)
                                                )
                                            }
                                        } else {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Icon(Icons.Rounded.Shield, null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(16.dp))
                                                Text("DRM Protected", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            }
                                        }

                                        IconButton(
                                            onClick = {
                                                if (nonDrm.isNotEmpty()) mediaPillCollapsed = true
                                                else activeTab?.id?.let { viewModel.dismissMediaBar(it) }
                                            },
                                            modifier = Modifier.size(28.dp)
                                        ) {
                                            Icon(Icons.Rounded.Close, "Collapse", modifier = Modifier.size(16.dp))
                                        }
                                    }
                                }
                            }

                            // Auto-Hiding Bottom Navigation Bar (Phones)
                            if (!isTablet) {
                                androidx.compose.animation.AnimatedVisibility(
                                    visible = bottomBarVisible,
                                    enter = slideInVertically(initialOffsetY = { it }),
                                    exit = slideOutVertically(targetOffsetY = { it }),
                                    modifier = Modifier.align(Alignment.BottomCenter)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .background(
                                                (if (isIncognito) ext.incognitoBg else MaterialTheme.colorScheme.surface)
                                                    .copy(alpha = 0.96f)
                                            )
                                            .border(
                                                width = 0.5.dp,
                                                color = ext.borderSubtle,
                                                shape = RoundedCornerShape(0.dp)
                                            )
                                            .navigationBarsPadding()
                                            .height(58.dp)
                                            .padding(horizontal = 8.dp),
                                        horizontalArrangement = Arrangement.SpaceAround,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        IconButton(
                                            onClick = { viewModel.goBack() },
                                            enabled = activeTab?.canGoBack == true || !isHome
                                        ) {
                                            Icon(
                                                Icons.AutoMirrored.Rounded.ArrowBack,
                                                contentDescription = "Back",
                                                tint = if (activeTab?.canGoBack == true || !isHome) MaterialTheme.colorScheme.onSurface
                                                else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.3f)
                                            )
                                        }
                                        IconButton(
                                            onClick = { viewModel.goForward() },
                                            enabled = activeTab?.canGoForward == true
                                        ) {
                                            Icon(
                                                Icons.AutoMirrored.Rounded.ArrowForward,
                                                contentDescription = "Forward",
                                                tint = if (activeTab?.canGoForward == true) MaterialTheme.colorScheme.onSurface
                                                else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.3f)
                                            )
                                        }
                                        IconButton(
                                            onClick = {
                                                if (isHome) {
                                                    omniboxInput = ""
                                                    omniboxFocused = true
                                                } else {
                                                    viewModel.goHome()
                                                }
                                            }
                                        ) {
                                            Icon(
                                                if (isHome) Icons.Rounded.Search else Icons.Rounded.Home,
                                                contentDescription = "Home",
                                                tint = accent
                                            )
                                        }
                                        TabsBadgeButton(
                                            count = tabs.size,
                                            accent = accent,
                                            onClick = { currentScreen = AppOverlayScreen.TABS }
                                        )
                                        VaultProgressButton(
                                            activeCount = downloadAgg.activeCount,
                                            progress = downloadAgg.averageProgress,
                                            accent = accent,
                                            onClick = {
                                                vaultInitialQueue = downloadAgg.activeCount > 0
                                                currentScreen = AppOverlayScreen.VAULT
                                            }
                                        )
                                        IconButton(onClick = { overflowMenuOpen = true }) {
                                            Icon(Icons.Rounded.MoreVert, contentDescription = "Menu")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Focused Omnibox Overlay with Google Search & Autocomplete Suggestions
        if (omniboxFocused) {
            OmniboxSearchOverlay(
                initialText = omniboxInput,
                accent = accent,
                suggestions = suggestions,
                onQueryChange = {
                    omniboxInput = it
                    viewModel.querySuggestions(it)
                },
                onSubmit = { query ->
                    omniboxFocused = false
                    viewModel.navigate(query)
                },
                onDismiss = {
                    omniboxFocused = false
                    viewModel.clearSuggestions()
                }
            )
        }

        // Fullscreen WebView HTML5 Video Gesture Overlay
        fullscreenView?.let { customView ->
            val nonDrmMedia = activeTab?.detectedMedia?.filter { !it.isDrmProtected }.orEmpty()
            WebFullscreenOverlay(
                customView = customView,
                seekIntervalSeconds = settings.seekIntervalSeconds,
                accentColor = accent,
                hasDownloadableMedia = nonDrmMedia.isNotEmpty(),
                onJsSeek = { delta -> viewModel.seekFullscreenWebVideo(delta) },
                onOpenDownloadSheet = { mediaSheetOpen = true },
                onExitFullscreen = { viewModel.exitFullscreenCustomView() }
            )
        }
    }

    // Aloha-style Media Download Bottom Sheet
    if (mediaSheetOpen) {
        MediaDownloadSheet(
            detectedMedia = activeTab?.detectedMedia.orEmpty(),
            drmDetectedOnPage = activeTab?.drmDetectedOnPage == true,
            vaultFolders = vaultFolders,
            showPublicDownloadsOption = settings.showPublicDownloadsInMenus,
            onDismiss = { mediaSheetOpen = false },
            onPlayInNativePlayer = { media, streamUrl ->
                mediaSheetOpen = false
                PlayerActivity.launch(
                    context = context,
                    url = streamUrl,
                    title = media.title,
                    headers = media.headers,
                    pageUrl = media.pageUrl,
                    isHls = media.kind == com.ronnyapps.ronnybrowser.media.MediaKind.HLS
                )
            },
            onStartDownload = { media, streamUrl, title, qLabel, folderId, estSize, durMs ->
                ensureNotificationPermission()
                viewModel.downloadEngine.enqueue(
                    media = media,
                    overrideUrl = streamUrl,
                    customTitle = title,
                    qualityLabel = qLabel,
                    folderId = folderId,
                    estimatedSizeBytes = estSize,
                    durationMs = durMs
                )
                mediaSheetOpen = false
                Toast.makeText(context, "Downloading to Private Vault", Toast.LENGTH_SHORT).show()
            }
        )
    }

    // Overflow Menu Bottom Sheet
    if (overflowMenuOpen) {
        ModalBottomSheet(
            onDismissRequest = { overflowMenuOpen = false },
            containerColor = ext.surfaceElevated
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .navigationBarsPadding()
            ) {
                // Quick action grid
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    MenuTile(Icons.Rounded.Add, "New Tab") {
                        overflowMenuOpen = false
                        viewModel.openNewTab(isIncognito = false)
                    }
                    MenuTile(Icons.Rounded.VisibilityOff, "Private") {
                        overflowMenuOpen = false
                        viewModel.openNewTab(isIncognito = true)
                    }
                    MenuTile(
                        if (isBookmarked) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                        if (isBookmarked) "Edit Star" else "Bookmark"
                    ) {
                        overflowMenuOpen = false
                        if (!isHome) showBookmarkEditor = true
                    }
                    MenuTile(Icons.Rounded.Share, "Share") {
                        overflowMenuOpen = false
                        if (!isHome) {
                            val send = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_TEXT, activeUrl)
                                putExtra(Intent.EXTRA_SUBJECT, activeTab?.title)
                            }
                            context.startActivity(Intent.createChooser(send, "Share link"))
                        }
                    }
                    MenuTile(Icons.Rounded.ContentCopy, "Copy") {
                        overflowMenuOpen = false
                        if (!isHome) {
                            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            cm.setPrimaryClip(ClipData.newPlainText("URL", activeUrl))
                            Toast.makeText(context, "Copied URL", Toast.LENGTH_SHORT).show()
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))
                HorizontalDivider(color = ext.borderSubtle)

                if (!isHome) {
                    MenuToggleRow(
                        icon = Icons.Rounded.DesktopWindows,
                        label = "Desktop Site",
                        checked = activeTab?.isDesktopMode == true,
                        accent = accent,
                        onToggle = {
                            viewModel.toggleDesktopSite()
                            overflowMenuOpen = false
                        }
                    )
                    MenuToggleRow(
                        icon = Icons.Rounded.Shield,
                        label = "Ad Blocker (${activeTab?.blockedCount ?: 0} blocked)",
                        checked = siteAdBlockEnabled,
                        accent = accent,
                        onToggle = {
                            if (activeHost.isNotBlank()) {
                                scope.launch {
                                    viewModel.settingsRepo.toggleSiteAdBlock(activeHost)
                                    viewModel.reloadForce()
                                }
                            }
                        }
                    )
                }

                MenuToggleRow(
                    icon = Icons.Rounded.DarkMode,
                    label = "Force Dark Webpages",
                    checked = settings.forceDarkWebpages,
                    accent = accent,
                    onToggle = {
                        scope.launch { viewModel.settingsRepo.setForceDarkWebpages(!settings.forceDarkWebpages) }
                    }
                )

                HorizontalDivider(color = ext.borderSubtle)

                if (!isHome) {
                    MenuActionRow(Icons.Rounded.FindInPage, "Find in Page") {
                        overflowMenuOpen = false
                        viewModel.toggleFindInPage(true)
                    }
                }
                MenuActionRow(Icons.Rounded.FolderSpecial, "Private Vault & Downloads") {
                    overflowMenuOpen = false
                    vaultInitialQueue = false
                    currentScreen = AppOverlayScreen.VAULT
                }
                MenuActionRow(Icons.Rounded.Bookmark, "Bookmarks") {
                    overflowMenuOpen = false
                    currentScreen = AppOverlayScreen.BOOKMARKS
                }
                MenuActionRow(Icons.Rounded.History, "History") {
                    overflowMenuOpen = false
                    currentScreen = AppOverlayScreen.HISTORY
                }
                MenuActionRow(Icons.Rounded.Settings, "Settings") {
                    overflowMenuOpen = false
                    currentScreen = AppOverlayScreen.SETTINGS
                }

                Spacer(Modifier.height(14.dp))
            }
        }
    }

    if (showBookmarkEditor && activeTab != null && !isHome) {
        val existing = bookmarks.firstOrNull { it.url == activeTab.url }
        BookmarkEditDialog(
            initial = existing ?: com.ronnyapps.ronnybrowser.data.local.BookmarkEntity(
                title = activeTab.title,
                url = activeTab.url,
                folder = "Favorites",
                isSpeedDial = false
            ),
            onDismiss = { showBookmarkEditor = false },
            onSave = { t, u, f, pin ->
                viewModel.saveBookmark(existing?.id ?: 0L, t, u, f, pin)
                showBookmarkEditor = false
                Toast.makeText(context, "Bookmark saved", Toast.LENGTH_SHORT).show()
            },
            onDelete = existing?.let { ex ->
                {
                    viewModel.deleteBookmark(ex)
                    showBookmarkEditor = false
                }
            }
        )
    }
}

@Composable
private fun WebViewContainerWithRefresh(
    tabId: String,
    isLoading: Boolean,
    viewModel: BrowserViewModel
) {
    AndroidView(
        factory = { ctx ->
            SwipeRefreshLayout(ctx).apply {
                setColorSchemeColors(0xFF38BDF8.toInt())
                setProgressBackgroundColorSchemeColor(0xFF131B2C.toInt())
                setOnRefreshListener {
                    viewModel.reloadForce()
                }
                val wv = viewModel.getOrCreateWebView(tabId)
                (wv.parent as? ViewGroup)?.removeView(wv)
                addView(
                    wv,
                    ViewGroup.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT
                    )
                )
                setOnChildScrollUpCallback { _, _ ->
                    wv.canScrollVertically(-1)
                }
                tag = tabId
            }
        },
        update = { swipe ->
            if (swipe.tag != tabId) {
                swipe.removeAllViews()
                val wv = viewModel.getOrCreateWebView(tabId)
                (wv.parent as? ViewGroup)?.removeView(wv)
                swipe.addView(
                    wv,
                    ViewGroup.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT
                    )
                )
                swipe.setOnChildScrollUpCallback { _, _ ->
                    wv.canScrollVertically(-1)
                }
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
    suggestions: List<com.ronnyapps.ronnybrowser.data.repository.OmniboxSuggestion>,
    onQueryChange: (String) -> Unit,
    onSubmit: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val ext = LocalRonnyColors.current
    var text by remember { mutableStateOf(initialText) }
    val focusRequester = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        runCatching { focusRequester.requestFocus() }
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
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Close")
            }
            Row(
                modifier = Modifier
                    .weight(1f)
                    .height(46.dp)
                    .clip(RoundedCornerShape(23.dp))
                    .background(ext.surfaceElevated)
                    .border(1.5.dp, accent, RoundedCornerShape(23.dp))
                    .padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                BasicTextField(
                    value = text,
                    onValueChange = {
                        text = it
                        onQueryChange(it)
                    },
                    singleLine = true,
                    textStyle = TextStyle(color = MaterialTheme.colorScheme.onSurface, fontSize = 15.sp),
                    cursorBrush = SolidColor(accent),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                    keyboardActions = KeyboardActions(onGo = { if (text.isNotBlank()) onSubmit(text) }),
                    decorationBox = { inner ->
                        if (text.isEmpty()) {
                            Text("Search Google or type URL...", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 15.sp)
                        }
                        inner()
                    },
                    modifier = Modifier
                        .weight(1f)
                        .focusRequester(focusRequester)
                )
                if (text.isNotEmpty()) {
                    IconButton(onClick = { text = ""; onQueryChange("") }, modifier = Modifier.size(28.dp)) {
                        Icon(Icons.Rounded.Close, "Clear", modifier = Modifier.size(18.dp))
                    }
                } else {
                    IconButton(
                        onClick = {
                            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            val clip = cm.primaryClip?.getItemAt(0)?.coerceToText(context)?.toString().orEmpty()
                            if (clip.isNotBlank()) onSubmit(clip)
                        },
                        modifier = Modifier.size(28.dp)
                    ) {
                        Icon(Icons.Rounded.ContentPaste, "Paste & Go", tint = accent, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }

        LazyColumn(modifier = Modifier.fillMaxWidth()) {
            if (text.isNotBlank()) {
                item(key = "go_query") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSubmit(text) }
                            .padding(horizontal = 20.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(Icons.Rounded.Search, null, tint = accent)
                        Text(
                            "Search Google / Go to \"$text\"",
                            fontWeight = FontWeight.SemiBold,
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
                        if (sug.isBookmark) Icons.Rounded.Bookmark else Icons.Rounded.History,
                        null,
                        tint = if (sug.isBookmark) Color(0xFFFBBF24) else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(sug.title, maxLines = 1, overflow = TextOverflow.Ellipsis, fontWeight = FontWeight.Medium)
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

@Composable
private fun TabsBadgeButton(
    count: Int,
    accent: Color,
    onClick: () -> Unit
) {
    IconButton(onClick = onClick) {
        Box(
            modifier = Modifier
                .size(23.dp)
                .clip(RoundedCornerShape(6.dp))
                .border(1.8.dp, accent, RoundedCornerShape(6.dp)),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = if (count > 99) "99" else "$count",
                fontSize = 11.sp,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun VaultProgressButton(
    activeCount: Int,
    progress: Float,
    accent: Color,
    onClick: () -> Unit
) {
    val animProgress by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "vault_ring"
    )
    IconButton(onClick = onClick) {
        Box(modifier = Modifier.size(34.dp), contentAlignment = Alignment.Center) {
            if (activeCount > 0) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val stroke = 2.6.dp.toPx()
                    drawArc(
                        color = accent.copy(alpha = 0.2f),
                        startAngle = 0f,
                        sweepAngle = 360f,
                        useCenter = false,
                        topLeft = Offset(stroke, stroke),
                        size = Size(size.width - stroke * 2, size.height - stroke * 2),
                        style = Stroke(width = stroke)
                    )
                    drawArc(
                        color = accent,
                        startAngle = -90f,
                        sweepAngle = (animProgress * 360f).coerceAtLeast(18f),
                        useCenter = false,
                        topLeft = Offset(stroke, stroke),
                        size = Size(size.width - stroke * 2, size.height - stroke * 2),
                        style = Stroke(width = stroke, cap = StrokeCap.Round)
                    )
                }
            }
            Icon(
                Icons.Rounded.Download,
                contentDescription = "Vault & Downloads",
                tint = if (activeCount > 0) accent else MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(21.dp)
            )
        }
    }
}

@Composable
private fun MenuTile(icon: ImageVector, label: String, onClick: () -> Unit) {
    val ext = LocalRonnyColors.current
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(ext.surfacePill),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, label, modifier = Modifier.size(20.dp))
        }
        Spacer(Modifier.height(4.dp))
        Text(label, style = MaterialTheme.typography.labelSmall)
    }
}

@Composable
private fun MenuActionRow(icon: ImageVector, label: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Icon(icon, label, modifier = Modifier.size(21.dp))
        Text(label, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun MenuToggleRow(
    icon: ImageVector,
    label: String,
    checked: Boolean,
    accent: Color,
    onToggle: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onToggle)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, label, modifier = Modifier.size(21.dp))
        Spacer(Modifier.width(14.dp))
        Text(label, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f))
        Switch(
            checked = checked,
            onCheckedChange = { onToggle() },
            colors = SwitchDefaults.colors(
                checkedTrackColor = accent,
                checkedThumbColor = Color(0xFF04070E)
            )
        )
    }
}
