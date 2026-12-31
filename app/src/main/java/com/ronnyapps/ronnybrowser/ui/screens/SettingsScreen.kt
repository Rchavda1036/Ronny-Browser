package com.ronnyapps.ronnybrowser.ui.screens

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Pin
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ronnyapps.ronnybrowser.BuildConfig
import com.ronnyapps.ronnybrowser.RonnyBrowserApp
import com.ronnyapps.ronnybrowser.core.FormatUtils
import com.ronnyapps.ronnybrowser.data.repository.AccentPreset
import com.ronnyapps.ronnybrowser.data.repository.AppThemeId
import com.ronnyapps.ronnybrowser.data.repository.BrowserSettings
import com.ronnyapps.ronnybrowser.data.repository.PasscodeScope
import com.ronnyapps.ronnybrowser.security.PasscodeManager
import com.ronnyapps.ronnybrowser.ui.components.RonnyStatusPillController
import com.ronnyapps.ronnybrowser.ui.components.StatusPillTone
import com.ronnyapps.ronnybrowser.ui.icons.RonnyIcons
import com.ronnyapps.ronnybrowser.ui.theme.LocalRonnyColors
import com.ronnyapps.ronnybrowser.ui.theme.LocalRonnyHaptics
import com.ronnyapps.ronnybrowser.ui.theme.contrastInkFor
import com.ronnyapps.ronnybrowser.ui.theme.ronnyPressScale
import com.ronnyapps.ronnybrowser.ui.theme.ronnySpecularBorder
import kotlinx.coroutines.launch

@Composable
fun SettingsScreen(
    settings: BrowserSettings,
    onBack: () -> Unit,
    onClearData: (history: Boolean, cacheAndCookies: Boolean) -> Unit
) {
    val context = LocalContext.current
    val app = context.applicationContext as RonnyBrowserApp
    val repo = app.settingsRepository
    val ext = LocalRonnyColors.current
    val haptics = LocalRonnyHaptics.current
    val scope = rememberCoroutineScope()

    var vaultSize by remember { mutableStateOf(0L) }
    var tempSize by remember { mutableStateOf(0L) }
    var showHomeDialog by remember { mutableStateOf(false) }
    var showClearConfirm by remember { mutableStateOf(false) }
    var activePasscodeMode by remember { mutableStateOf<PasscodeMode?>(null) }

    val biometricSupported = remember(context) { PasscodeManager.isBiometricAvailable(context) }

    LaunchedEffect(Unit) {
        vaultSize = app.vaultStorage.computeVaultUsageBytes()
        tempSize = app.vaultStorage.computeTempUsageBytes()
    }

    // Fullscreen Passcode Setup / Change / Disable overlay
    activePasscodeMode?.let { mode ->
        PasscodeScreen(
            mode = mode,
            title = when (mode) {
                PasscodeMode.SETUP -> "Set 4-Digit Passcode"
                PasscodeMode.CHANGE -> "Change Passcode"
                PasscodeMode.DISABLE -> "Disable Passcode"
                PasscodeMode.UNLOCK -> "Unlock"
            },
            subtitle = "",
            saltBase64 = settings.passcodeSaltBase64,
            expectedHashHex = settings.passcodeHashHex,
            biometricEnabled = settings.biometricUnlockEnabled,
            onUnlocked = { activePasscodeMode = null },
            onNewPinSaved = { salt, hash ->
                scope.launch {
                    repo.savePasscode(salt, hash)
                    RonnyStatusPillController.show("Passcode saved securely", RonnyIcons.Lock, StatusPillTone.SUCCESS)
                }
                activePasscodeMode = null
            },
            onDisabled = {
                scope.launch {
                    repo.disablePasscode()
                    RonnyStatusPillController.show("Passcode disabled", RonnyIcons.Unlock, StatusPillTone.DEFAULT)
                }
                activePasscodeMode = null
            },
            onCancel = { activePasscodeMode = null }
        )
        return
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(RonnyIcons.ArrowLeft, "Back", tint = MaterialTheme.colorScheme.onBackground)
            }
            Text(
                "Settings",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground
            )
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .navigationBarsPadding(),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 720.dp),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                // 1. General (incl. Keep Google SafeSearch Off!)
                item {
                    SettingsGroupCard("General") {
                        SettingRowItem(
                            title = "Search Engine",
                            subtitle = "Google (Default, private, zero telemetry)"
                        )
                        HorizontalDivider(color = ext.borderSubtle)
                        SettingSwitchItem(
                            title = "Keep Google SafeSearch Off",
                            subtitle = "Automatically ensures safe=off on Google Search URLs",
                            checked = settings.keepGoogleSafeSearchOff,
                            onCheckedChange = { v -> scope.launch { repo.setKeepGoogleSafeSearchOff(v) } }
                        )
                        HorizontalDivider(color = ext.borderSubtle)
                        SettingRowItem(
                            title = "Home Page",
                            subtitle = settings.homePageUrl,
                            onClick = { showHomeDialog = true }
                        )
                        HorizontalDivider(color = ext.borderSubtle)
                        SettingSwitchItem(
                            title = "Ad & Tracker Blocker",
                            subtitle = "Strips popups, ad overlays, and redirect traps",
                            checked = settings.adBlockEnabled,
                            onCheckedChange = { v -> scope.launch { repo.setAdBlockEnabled(v) } }
                        )
                        if (settings.adBlockWhitelistedHosts.isNotEmpty()) {
                            HorizontalDivider(color = ext.borderSubtle)
                            SettingRowItem(
                                title = "Reset Site Exceptions",
                                subtitle = "${settings.adBlockWhitelistedHosts.size} whitelisted site(s)",
                                onClick = {
                                    scope.launch { repo.clearAdBlockWhitelist() }
                                    RonnyStatusPillController.show("Ad-blocker whitelist cleared", RonnyIcons.Shield, StatusPillTone.ACCENT)
                                }
                            )
                        }
                    }
                }

                // 2. Appearance — 10 Curated Themes + 8 Accent Colors + Tactile Haptics
                item {
                    SettingsGroupCard("Appearance") {
                        Text(
                            "Theme (10 Curated Themes)",
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 10.dp)
                        )
                        val themeRows = AppThemeId.entries.chunked(2)
                        Column(
                            modifier = Modifier.padding(horizontal = 12.dp).padding(bottom = 14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            themeRows.forEach { pair ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    pair.forEach { theme ->
                                        val selected = settings.themeId == theme
                                        ThemeSwatchCard(
                                            theme = theme,
                                            selected = selected,
                                            accentRing = ext.accentPrimary,
                                            modifier = Modifier.weight(1f),
                                            onClick = {
                                                haptics.tick()
                                                scope.launch { repo.setThemeId(theme) }
                                            }
                                        )
                                    }
                                    if (pair.size == 1) Spacer(Modifier.weight(1f))
                                }
                            }
                        }

                        HorizontalDivider(color = ext.borderSubtle)

                        Text(
                            "Accent Color",
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 10.dp)
                        )
                        val accentRows = AccentPreset.entries.chunked(4)
                        Column(
                            modifier = Modifier.padding(horizontal = 16.dp).padding(bottom = 14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            accentRows.forEach { row ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    row.forEach { preset ->
                                        val selected = settings.accentPreset == preset
                                        val swatchColor = Color(
                                            if (settings.themeId.isDark) preset.darkPrimaryHex else preset.lightPrimaryHex
                                        )
                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            modifier = Modifier
                                                .width(68.dp)
                                                .ronnyPressScale(0.92f)
                                                .clip(RoundedCornerShape(10.dp))
                                                .clickable {
                                                    haptics.tick()
                                                    scope.launch { repo.setAccentPreset(preset) }
                                                }
                                                .padding(vertical = 4.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(34.dp)
                                                    .clip(CircleShape)
                                                    .background(swatchColor)
                                                    .border(
                                                        width = if (selected) 2.5.dp else 1.dp,
                                                        color = if (selected) MaterialTheme.colorScheme.onBackground else ext.borderSubtle,
                                                        shape = CircleShape
                                                    ),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                if (selected) {
                                                    Icon(
                                                        Icons.Rounded.Check,
                                                        null,
                                                        tint = contrastInkFor(swatchColor),
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                }
                                            }
                                            Spacer(Modifier.height(4.dp))
                                            Text(
                                                preset.displayName.substringBefore(' '),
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

                        HorizontalDivider(color = ext.borderSubtle)

                        SettingSwitchItem(
                            title = "Force Dark Mode on Webpages",
                            subtitle = "Darkens bright sites while keeping videos & images crisp",
                            checked = settings.forceDarkWebpages,
                            onCheckedChange = { v -> scope.launch { repo.setForceDarkWebpages(v) } }
                        )

                        HorizontalDivider(color = ext.borderSubtle)

                        SettingSwitchItem(
                            title = "Auto-Hide Top & Bottom Bars",
                            subtitle = "Hides address & nav bars smoothly while scrolling down",
                            checked = settings.bottomBarAutoHide,
                            onCheckedChange = { v -> scope.launch { repo.setBottomBarAutoHide(v) } }
                        )

                        HorizontalDivider(color = ext.borderSubtle)

                        SettingSwitchItem(
                            title = "Tactile Haptics",
                            subtitle = "Subtle micro-vibrations on taps, swipes, swatches, and controls",
                            checked = settings.tactileHapticsEnabled,
                            leadingIcon = Icons.Rounded.Vibration,
                            onCheckedChange = { v -> scope.launch { repo.setTactileHapticsEnabled(v) } }
                        )
                    }
                }

                // 3. Security & 4-Digit Passcode
                item {
                    SettingsGroupCard("Security & Passcode") {
                        SettingSwitchItem(
                            title = "4-Digit Passcode Lock",
                            subtitle = if (settings.passcodeEnabled) "Active (${settings.passcodeScope.displayName})"
                            else "Protect your Private Vault or entire browser with a PIN",
                            checked = settings.passcodeEnabled,
                            onCheckedChange = { wantEnable ->
                                activePasscodeMode = if (wantEnable) PasscodeMode.SETUP else PasscodeMode.DISABLE
                            }
                        )
                        if (settings.passcodeEnabled) {
                            HorizontalDivider(color = ext.borderSubtle)
                            SettingRowItem(
                                title = "Change 4-Digit Passcode",
                                subtitle = "Requires verifying your current PIN",
                                trailingIcon = Icons.Rounded.Pin,
                                onClick = { activePasscodeMode = PasscodeMode.CHANGE }
                            )
                            HorizontalDivider(color = ext.borderSubtle)
                            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                                Text(
                                    "Lock Scope",
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(Modifier.height(8.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    PasscodeScope.entries.forEach { s ->
                                        FilterChip(
                                            selected = settings.passcodeScope == s,
                                            onClick = {
                                                haptics.tick()
                                                scope.launch { repo.setPasscodeScope(s) }
                                            },
                                            label = {
                                                Text(
                                                    if (s == PasscodeScope.VAULT_ONLY) "Private Vault" else "Entire App"
                                                )
                                            }
                                        )
                                    }
                                }
                            }
                            if (biometricSupported) {
                                HorizontalDivider(color = ext.borderSubtle)
                                SettingSwitchItem(
                                    title = "Biometric / Fingerprint Unlock",
                                    subtitle = "Quick-unlock using device biometrics",
                                    checked = settings.biometricUnlockEnabled,
                                    leadingIcon = Icons.Rounded.Fingerprint,
                                    onCheckedChange = { v -> scope.launch { repo.setBiometricUnlockEnabled(v) } }
                                )
                            }
                        }
                    }
                }

                // 4. Video Player
                item {
                    SettingsGroupCard("Video Player") {
                        Text(
                            "Double-Tap Seek Interval",
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 6.dp)
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp).padding(bottom = 12.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(5, 10, 15).forEach { sec ->
                                FilterChip(
                                    selected = settings.seekIntervalSeconds == sec,
                                    onClick = {
                                        haptics.tick()
                                        scope.launch { repo.setSeekIntervalSeconds(sec) }
                                    },
                                    label = { Text("${sec}s") }
                                )
                            }
                        }
                        HorizontalDivider(color = ext.borderSubtle)
                        SettingSwitchItem(
                            title = "Auto-Open Native Player",
                            subtitle = "Launch direct video links inside Ronny Media3 Player",
                            checked = settings.autoOpenNativePlayer,
                            onCheckedChange = { v -> scope.launch { repo.setAutoOpenNativePlayer(v) } }
                        )
                        HorizontalDivider(color = ext.borderSubtle)
                        SettingSwitchItem(
                            title = "Background Audio Playback",
                            subtitle = "Keep audio playing when switching apps",
                            checked = settings.backgroundAudioPlayback,
                            onCheckedChange = { v -> scope.launch { repo.setBackgroundAudioPlayback(v) } }
                        )
                    }
                }

                // 5. Downloads & Vault
                item {
                    SettingsGroupCard("Downloads & Vault") {
                        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Max Concurrent Downloads", fontWeight = FontWeight.Medium, color = MaterialTheme.colorScheme.onSurface)
                                Text("${settings.maxConcurrentDownloads}", color = ext.accentPrimary, fontWeight = FontWeight.Bold)
                            }
                            Slider(
                                value = settings.maxConcurrentDownloads.toFloat(),
                                onValueChange = { v ->
                                    val next = v.toInt()
                                    if (next != settings.maxConcurrentDownloads) {
                                        haptics.tick()
                                        scope.launch { repo.setMaxConcurrentDownloads(next) }
                                    }
                                },
                                valueRange = 1f..5f,
                                steps = 3,
                                colors = SliderDefaults.colors(
                                    thumbColor = ext.accentPrimary,
                                    activeTrackColor = ext.accentPrimary
                                )
                            )
                        }
                        HorizontalDivider(color = ext.borderSubtle)
                        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Download Threads (Speed)", fontWeight = FontWeight.Medium, color = MaterialTheme.colorScheme.onSurface)
                                Text("${settings.downloadThreadCount} threads", color = ext.accentPrimary, fontWeight = FontWeight.Bold)
                            }
                            Spacer(Modifier.height(2.dp))
                            Text(
                                "Multi-threaded byte-range chunking with dynamic work-stealing & zero-copy writes",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Slider(
                                value = settings.downloadThreadCount.toFloat(),
                                onValueChange = { v ->
                                    val next = v.toInt().coerceIn(4, 8)
                                    if (next != settings.downloadThreadCount) {
                                        haptics.tick()
                                        scope.launch { repo.setDownloadThreadCount(next) }
                                    }
                                },
                                valueRange = 4f..8f,
                                steps = 3,
                                colors = SliderDefaults.colors(
                                    thumbColor = ext.accentPrimary,
                                    activeTrackColor = ext.accentPrimary
                                )
                            )
                        }
                        HorizontalDivider(color = ext.borderSubtle)
                        SettingSwitchItem(
                            title = "Show Public Phone Downloads in Folder/Move Menu",
                            subtitle = "OFF by default to prevent accidental moves from Private Vault to public Gallery",
                            checked = settings.showPublicDownloadsInMenus,
                            onCheckedChange = { v -> scope.launch { repo.setShowPublicDownloadsInMenus(v) } }
                        )
                        HorizontalDivider(color = ext.borderSubtle)
                        SettingSwitchItem(
                            title = "Show Video Thumbnails",
                            subtitle = "OFF by default for discreet Private Vault cards; use the Vault eye icon anytime",
                            checked = settings.showVaultThumbnails,
                            onCheckedChange = { v -> scope.launch { repo.setShowVaultThumbnails(v) } }
                        )
                        HorizontalDivider(color = ext.borderSubtle)
                        SettingSwitchItem(
                            title = "Discreet Download Notifications",
                            subtitle = "Hides video titles & filenames on the notification shade",
                            checked = settings.discreetNotifications,
                            onCheckedChange = { v -> scope.launch { repo.setDiscreetNotifications(v) } }
                        )
                        HorizontalDivider(color = ext.borderSubtle)
                        SettingRowItem(
                            title = "Vault Storage Usage",
                            subtitle = "Private Vault: ${FormatUtils.formatBytes(vaultSize)} • Temp cache: ${FormatUtils.formatBytes(tempSize)}",
                            trailingIcon = Icons.Rounded.CleaningServices,
                            onClick = {
                                app.vaultStorage.clearAllTemp()
                                scope.launch {
                                    tempSize = app.vaultStorage.computeTempUsageBytes()
                                    vaultSize = app.vaultStorage.computeVaultUsageBytes()
                                }
                                RonnyStatusPillController.show("Temporary fragments cleared", RonnyIcons.CheckCircle, StatusPillTone.SUCCESS)
                            }
                        )
                    }
                }

                // 6. Privacy & Security
                item {
                    SettingsGroupCard("Privacy & Security") {
                        SettingSwitchItem(
                            title = "Hide Content in Recent Apps",
                            subtitle = "Covers Recent Apps previews with the Ronny logo while keeping screenshots & screen recording allowed",
                            checked = settings.hideRecentsContent,
                            leadingIcon = RonnyIcons.EyeOff,
                            onCheckedChange = { v -> scope.launch { repo.setHideRecentsContent(v) } }
                        )
                        HorizontalDivider(color = ext.borderSubtle)
                        SettingRowItem(
                            title = "Clear Browsing History, Cache & Cookies",
                            subtitle = "Private Vault files are never affected",
                            trailingIcon = RonnyIcons.Trash,
                            onClick = { showClearConfirm = true }
                        )
                        HorizontalDivider(color = ext.borderSubtle)
                        SettingRowItem(
                            title = "Clear Saved Download Source Links",
                            subtitle = "Purges the SHA-256 link recovery ledger (Vault files stay safe)",
                            trailingIcon = RonnyIcons.Trash,
                            onClick = {
                                scope.launch(kotlinx.coroutines.Dispatchers.IO) {
                                    app.database.downloadSourceLedgerDao().clearAll()
                                }
                                RonnyStatusPillController.show("Source link ledger cleared", RonnyIcons.CheckCircle, StatusPillTone.SUCCESS)
                            }
                        )
                        HorizontalDivider(color = ext.borderSubtle)
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(RonnyIcons.Shield, null, tint = ext.accentPrimary, modifier = Modifier.size(20.dp))
                            Text(
                                "Offline-first: No VPN, no cloud sync, no telemetry, no ads.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                // About
                item {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(RonnyIcons.Lock, null, tint = ext.accentPrimary, modifier = Modifier.size(16.dp))
                            Text(
                                "Ronny Browser v${BuildConfig.VERSION_NAME}",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                        }
                        Text(
                            "by Ronny Apps • com.ronnyapps.ronnybrowser",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }

    if (showHomeDialog) {
        var urlInput by remember { mutableStateOf(settings.homePageUrl) }
        AlertDialog(
            onDismissRequest = { showHomeDialog = false },
            title = { Text("Home Page URL") },
            text = {
                OutlinedTextField(
                    value = urlInput,
                    onValueChange = { urlInput = it },
                    placeholder = { Text("about:home") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            },
            dismissButton = { TextButton(onClick = { showHomeDialog = false }) { Text("Cancel") } },
            confirmButton = {
                TextButton(onClick = {
                    scope.launch { repo.setHomePageUrl(urlInput) }
                    showHomeDialog = false
                }) { Text("Save", fontWeight = FontWeight.Bold) }
            }
        )
    }

    if (showClearConfirm) {
        AlertDialog(
            onDismissRequest = { showClearConfirm = false },
            title = { Text("Clear Browsing Data?") },
            text = { Text("Clears all history, cookies, and web cache. Private Vault files stay safe.") },
            dismissButton = { TextButton(onClick = { showClearConfirm = false }) { Text("Cancel") } },
            confirmButton = {
                TextButton(onClick = {
                    onClearData(true, true)
                    showClearConfirm = false
                    RonnyStatusPillController.show("Browsing data cleared", RonnyIcons.CheckCircle, StatusPillTone.SUCCESS)
                }) { Text("Clear All", color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold) }
            }
        )
    }
}

@Composable
private fun ThemeSwatchCard(
    theme: AppThemeId,
    selected: Boolean,
    accentRing: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val bg = Color(theme.backgroundHex)
    val card = Color(theme.surfaceContainerHex)
    val ink = Color(theme.onBackgroundHex)
    val outline = Color(theme.outlineHex)
    val cardShape = RoundedCornerShape(14.dp)

    Row(
        modifier = modifier
            .ronnyPressScale(0.95f)
            .clip(cardShape)
            .background(card)
            .border(
                width = if (selected) 1.75.dp else 0.75.dp,
                color = if (selected) accentRing else outline,
                shape = cardShape
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier
                .size(28.dp)
                .clip(CircleShape)
                .background(bg)
                .border(1.dp, ink.copy(alpha = 0.25f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            if (selected) {
                Icon(RonnyIcons.Check, null, tint = ink, modifier = Modifier.size(14.dp))
            }
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                theme.displayName,
                color = ink,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                if (theme.isDark) "Dark" else "Light",
                color = ink.copy(alpha = 0.62f),
                fontSize = 10.sp
            )
        }
    }
}

@Composable
private fun SettingsGroupCard(
    title: String,
    content: @Composable () -> Unit
) {
    val ext = LocalRonnyColors.current
    val shape = RoundedCornerShape(18.dp)
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            title,
            style = MaterialTheme.typography.labelLarge,
            color = ext.accentPrimary,
            modifier = Modifier.padding(start = 6.dp)
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(shape)
                .background(MaterialTheme.colorScheme.surfaceContainer)
                .ronnySpecularBorder(shape = shape, width = 0.75.dp)
        ) {
            content()
        }
    }
}

@Composable
private fun SettingRowItem(
    title: String,
    subtitle: String,
    trailingIcon: androidx.compose.ui.graphics.vector.ImageVector? = null,
    onClick: (() -> Unit)? = null
) {
    val haptics = LocalRonnyHaptics.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (onClick != null) Modifier.clickable {
                    haptics.tap()
                    onClick()
                } else Modifier
            )
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium, color = MaterialTheme.colorScheme.onSurface)
            Spacer(Modifier.height(2.dp))
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (trailingIcon != null) {
            Spacer(Modifier.width(10.dp))
            Icon(trailingIcon, null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(20.dp))
        }
    }
}

@Composable
private fun SettingSwitchItem(
    title: String,
    subtitle: String,
    checked: Boolean,
    leadingIcon: androidx.compose.ui.graphics.vector.ImageVector? = null,
    onCheckedChange: (Boolean) -> Unit
) {
    val ext = LocalRonnyColors.current
    val haptics = LocalRonnyHaptics.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable {
                haptics.tap()
                onCheckedChange(!checked)
            }
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (leadingIcon != null) {
            Icon(leadingIcon, null, tint = ext.accentPrimary, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(12.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium, color = MaterialTheme.colorScheme.onSurface)
            Spacer(Modifier.height(2.dp))
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(Modifier.width(12.dp))
        Switch(
            checked = checked,
            onCheckedChange = {
                haptics.tap()
                onCheckedChange(it)
            },
            colors = SwitchDefaults.colors(
                checkedTrackColor = ext.accentPrimary,
                checkedThumbColor = ext.onAccentPrimary
            )
        )
    }
}
