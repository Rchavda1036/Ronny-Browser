package com.ronnyapps.ronnybrowser

import android.content.Intent
import android.content.res.Configuration
import android.os.Bundle
import android.os.SystemClock
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.core.view.WindowCompat
import androidx.fragment.app.FragmentActivity
import com.ronnyapps.ronnybrowser.browser.BrowserViewModel
import com.ronnyapps.ronnybrowser.data.repository.PasscodeScope
import com.ronnyapps.ronnybrowser.ui.components.RonnyBrandBadge
import com.ronnyapps.ronnybrowser.ui.components.RonnyStatusPillHost
import com.ronnyapps.ronnybrowser.ui.components.RonnyThemeRevealOverlay
import com.ronnyapps.ronnybrowser.ui.screens.BrowserScreen
import com.ronnyapps.ronnybrowser.ui.screens.PasscodeMode
import com.ronnyapps.ronnybrowser.ui.screens.PasscodeScreen
import com.ronnyapps.ronnybrowser.ui.theme.RonnyBrowserTheme

class MainActivity : FragmentActivity() {
    private val viewModel: BrowserViewModel by viewModels()
    private var openVaultTrigger by mutableStateOf(false)
    private var appUnlocked by mutableStateOf(false)
    private var vaultRelockTick by mutableIntStateOf(0)
    private var lastBackgroundedElapsedMs: Long = 0L
    private var isRecentsPrivacyActive by mutableStateOf(false)

    companion object {
        private const val PASSCODE_GRACE_MS = 5_000L
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        handleIncomingIntent(intent)

        setContent {
            val settings by viewModel.settings.collectAsState()

            SideEffect {
                val controller = WindowCompat.getInsetsController(window, window.decorView)
                val lightIcons = !settings.themeId.isDark
                controller.isAppearanceLightStatusBars = lightIcons
                controller.isAppearanceLightNavigationBars = lightIcons
            }

            RonnyBrowserTheme(
                themeId = settings.themeId,
                accentPreset = settings.accentPreset,
                tactileHapticsEnabled = settings.tactileHapticsEnabled
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    val requireWholeAppLock = settings.passcodeEnabled &&
                        settings.passcodeScope == PasscodeScope.WHOLE_APP &&
                        settings.passcodeHashHex.isNotBlank() &&
                        !appUnlocked

                    if (requireWholeAppLock) {
                        PasscodeScreen(
                            mode = PasscodeMode.UNLOCK,
                            title = "Ronny Browser",
                            subtitle = "Enter your 4-digit passcode to continue",
                            saltBase64 = settings.passcodeSaltBase64,
                            expectedHashHex = settings.passcodeHashHex,
                            biometricEnabled = settings.biometricUnlockEnabled,
                            onUnlocked = { appUnlocked = true }
                        )
                    } else {
                        BrowserScreen(
                            viewModel = viewModel,
                            openVaultTrigger = openVaultTrigger,
                            vaultRelockTick = vaultRelockTick,
                            onConsumeVaultTrigger = { openVaultTrigger = false }
                        )
                    }

                    // Telegram-style circular theme reveal overlay (420ms GPU Canvas)
                    RonnyThemeRevealOverlay()

                    // Dynamic Island-style top morphing status pill (2.5s auto-dismiss)
                    RonnyStatusPillHost(modifier = Modifier.align(Alignment.TopCenter))

                    // Ronny Logo Recents cover shown ONLY on user leave / true ON_STOP
                    // (never on ON_PAUSE or onWindowFocusChanged — zero notification-shade flash)
                    if (isRecentsPrivacyActive && settings.hideRecentsContent) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .zIndex(1000f)
                                .background(MaterialTheme.colorScheme.background),
                            contentAlignment = Alignment.Center
                        ) {
                            RonnyBrandBadge(size = 132.dp)
                        }
                    }
                }
            }
        }
    }

    override fun onUserLeaveHint() {
        super.onUserLeaveHint()
        if (viewModel.settings.value.hideRecentsContent) {
            isRecentsPrivacyActive = true
        }
    }

    override fun onStart() {
        super.onStart()
        isRecentsPrivacyActive = false
    }

    override fun onResume() {
        super.onResume()
        isRecentsPrivacyActive = false
        if (lastBackgroundedElapsedMs > 0L) {
            val elapsed = SystemClock.elapsedRealtime() - lastBackgroundedElapsedMs
            lastBackgroundedElapsedMs = 0L
            // 5-second grace period: quick switches/notification checks never re-lock
            if (elapsed > PASSCODE_GRACE_MS) {
                val s = viewModel.settings.value
                if (s.passcodeEnabled && s.passcodeHashHex.isNotBlank()) {
                    if (s.passcodeScope == PasscodeScope.WHOLE_APP) {
                        appUnlocked = false
                    } else {
                        vaultRelockTick += 1
                    }
                }
            }
        }
    }

    override fun onStop() {
        super.onStop()
        lastBackgroundedElapsedMs = SystemClock.elapsedRealtime()
        if (viewModel.settings.value.hideRecentsContent) {
            isRecentsPrivacyActive = true
        }
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        // Reset any stuck WebView scale/viewport when rotating between landscape and portrait
        if (viewModel.fullscreenCustomView.value == null) {
            viewModel.resetActiveWebViewViewport()
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIncomingIntent(intent)
    }

    private fun handleIncomingIntent(intent: Intent?) {
        if (intent == null) return
        if (intent.getBooleanExtra("open_vault", false)) {
            openVaultTrigger = true
            intent.removeExtra("open_vault")
        }
        val dataUrl = intent.dataString
        if (intent.action == Intent.ACTION_VIEW && !dataUrl.isNullOrBlank()) {
            viewModel.openNewTab(url = dataUrl, isIncognito = false, switchToIt = true)
        }
    }
}
