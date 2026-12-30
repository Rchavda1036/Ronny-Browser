package com.ronnyapps.ronnybrowser

import android.content.Intent
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.core.view.WindowCompat
import androidx.fragment.app.FragmentActivity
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
                accentPreset = settings.accentPreset
            ) {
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
            }
        }
    }

    override fun onStop() {
        super.onStop()
        wentToBackground = true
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
