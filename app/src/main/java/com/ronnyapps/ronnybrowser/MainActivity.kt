package com.ronnyapps.ronnybrowser

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.ronnyapps.ronnybrowser.browser.BrowserViewModel
import com.ronnyapps.ronnybrowser.ui.screens.BrowserScreen
import com.ronnyapps.ronnybrowser.ui.theme.RonnyBrowserTheme

class MainActivity : ComponentActivity() {
    private val viewModel: BrowserViewModel by viewModels()
    private var openVaultTrigger by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        handleIncomingIntent(intent)

        setContent {
            val settings by viewModel.settings.collectAsState()
            RonnyBrowserTheme(
                themeMode = settings.themeMode,
                accentPreset = settings.accentPreset
            ) {
                BrowserScreen(
                    viewModel = viewModel,
                    openVaultTrigger = openVaultTrigger,
                    onConsumeVaultTrigger = { openVaultTrigger = false }
                )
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
