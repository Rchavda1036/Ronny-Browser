package com.ronnyapps.ronnybrowser

import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.zIndex
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.core.view.WindowCompat
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.ronnyapps.ronnybrowser.browser.BrowserViewModel
import com.ronnyapps.ronnybrowser.data.repository.PasscodeScope
import com.ronnyapps.ronnybrowser.ui.screens.BrowserScreen
import com.ronnyapps.ronnybrowser.ui.screens.PasscodeMode
import com.ronnyapps.ronnybrowser.ui.screens.PasscodeScreen
import com.ronnyapps.ronnybrowser.ui.theme.RonnyBrowserTheme

class MainActivity : FragmentActivity() {
    private val viewModel: BrowserViewModel by viewModels()
    private var openVaultTrigger by mutableStateOf(false)
    private var appUnlocked by mutableStateOf(false)
    private var wentToBackground by mutableStateOf(false)
    private var showPrivacyCurtain by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        // Enable secure Recents protection immediately before first frame
        applyRecentsPrivacyFlags(true)
        enableEdgeToEdge()
        handleIncomingIntent(intent)

        setContent {
            val settings by viewModel.settings.collectAsState()

            SideEffect {
                val controller = WindowCompat.getInsetsController(window, window.decorView)
                val lightIcons = !settings.themeId.isDark
                controller.isAppearanceLightStatusBars = lightIcons
                controller.isAppearanceLightNavigationBars = lightIcons
                applyRecentsPrivacyFlags(settings.hideRecentsContent)
            }

            DisposableEffect(lifecycle, settings.hideRecentsContent) {
                val observer = LifecycleEventObserver { _, event ->
                    when (event) {
                        Lifecycle.Event.ON_PAUSE, Lifecycle.Event.ON_STOP -> {
                            if (settings.hideRecentsContent) {
                                showPrivacyCurtain = true
                            }
                        }
                        Lifecycle.Event.ON_RESUME -> {
                            showPrivacyCurtain = false
                        }
                        else -> Unit
                    }
                }
                lifecycle.addObserver(observer)
                onDispose { lifecycle.removeObserver(observer) }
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
                            onConsumeVaultTrigger = { openVaultTrigger = false }
                        )
                    }

                    // Double-layer zero-leak opaque black privacy curtain for Recent Apps tray
                    if (showPrivacyCurtain && settings.hideRecentsContent) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .zIndex(1000f)
                                .background(Color.Black)
                        )
                    }
                }
            }
        }
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (!hasFocus && viewModel.settings.value.hideRecentsContent) {
            showPrivacyCurtain = true
        } else if (hasFocus) {
            showPrivacyCurtain = false
        }
    }

    private fun applyRecentsPrivacyFlags(hideInRecents: Boolean) {
        if (hideInRecents) {
            window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        } else {
            window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            setRecentsScreenshotEnabled(!hideInRecents)
        }
    }

    override fun onStop() {
        super.onStop()
        wentToBackground = true
        if (viewModel.settings.value.hideRecentsContent) {
            showPrivacyCurtain = true
        }
    }

    override fun onStart() {
        super.onStart()
        if (wentToBackground) {
            wentToBackground = false
            val s = viewModel.settings.value
            if (s.passcodeEnabled && s.passcodeScope == PasscodeScope.WHOLE_APP) {
                appUnlocked = false
            }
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
