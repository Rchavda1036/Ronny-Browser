package com.ronnyapps.ronnybrowser.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Pin
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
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
import androidx.compose.ui.layout.onGloballyPositioned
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
    activeHost: String = "",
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
    var adWhitelistInput by remember { mutableStateOf("") }
    var popupAllowInput by remember { mutableStateOf("") }
    var darkRuleInput by remember { mutableStateOf("") }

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
                // 1. General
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
                    }
                }

                // 2. Home Page Customization (Dedicated Section)
                item {
                    SettingsGroupCard("Home Page") {
                        SettingRowItem(
                            title = "Home Page URL",
                            subtitle = settings.homePageUrl,
                            onClick = { showHomeDialog = true }
                        )
                        HorizontalDivider(color = ext.borderSubtle)
                        SettingSwitchItem(
                            title = "Logo-Only / Minimal Mode",
                            subtitle = "Shows only the Ronny logo & search bar, hiding all shortcuts",
                            checked = settings.homeLogoOnlyMode,
                            onCheckedChange = { v -> scope.launch { repo.setHomeLogoOnlyMode(v) } }
                        )
                        if (!settings.homeLogoOnlyMode) {
                            HorizontalDivider(color = ext.borderSubtle)
                            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                                Text(
                                    "Speed Dial Columns",
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(Modifier.height(6.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    listOf(3, 4, 5, 6).forEach { cols ->
                                        FilterChip(
                                            selected = settings.homeSpeedDialColumns == cols,
                                            onClick = {
                                                haptics.tick()
                                                scope.launch { repo.setHomeSpeedDialColumns(cols) }
                                            },
                                            label = { Text("$cols Col") },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = ext.accentPrimary.copy(alpha = 0.2f),
                                                selectedLabelColor = ext.accentPrimary
                                            )
                                        )
                                    }
                                }
                            }
                            HorizontalDivider(color = ext.borderSubtle)
                            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                                Text(
                                    "Speed Dial Rows",
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(Modifier.height(6.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    listOf(0, 1, 2, 3, 4).forEach { rows ->
                                        FilterChip(
                                            selected = settings.homeSpeedDialRows == rows,
                                            onClick = {
                                                haptics.tick()
                                                scope.launch { repo.setHomeSpeedDialRows(rows) }
                                            },
                                            label = { Text(if (rows == 0) "All" else "$rows Row${if (rows == 1) "" else "s"}") },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = ext.accentPrimary.copy(alpha = 0.2f),
                                                selectedLabelColor = ext.accentPrimary
                                            )
                                        )
                                    }
                                }
                            }
                            HorizontalDivider(color = ext.borderSubtle)
                            SettingSwitchItem(
                                title = "Frequently Visited Sites",
                                subtitle = "Show top visited sites below Speed Dial",
                                checked = settings.homeShowFrequentlyVisited,
                                onCheckedChange = { v -> scope.launch { repo.setHomeShowFrequentlyVisited(v) } }
                            )
                            HorizontalDivider(color = ext.borderSubtle)
                            SettingSwitchItem(
                                title = "Show Shortcut Labels",
                                subtitle = "Display site names under Speed Dial & Frequently Visited icons",
                                checked = settings.homeShowShortcutLabels,
                                onCheckedChange = { v -> scope.launch { repo.setHomeShowShortcutLabels(v) } }
                            )
                        }
                    }
                }

                // 3. Appearance — 10 Curated Themes + 8 Accent Colors + Natural Website Dark Mode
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

                        // Website Dark Mode Master + Per-Site Rules (Exclude / Force Apply)
                        SettingSwitchItem(
                            title = "Website Dark Mode",
                            subtitle = "Uses native dark themes (YouTube, GitHub) & soft charcoal fallback without double-inverting",
                            checked = settings.forceDarkWebpages,
                            leadingIcon = RonnyIcons.Moon,
                            onCheckedChange = { v -> scope.launch { repo.setForceDarkWebpages(v) } }
                        )
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp)
                                .padding(bottom = 14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                "Per-Site Dark Mode Rules",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            if (activeHost.isNotBlank()) {
                                val isEx = activeHost in settings.darkModeExcludedHosts
                                val isFo = activeHost in settings.darkModeForcedHosts
                                Row(
                                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    FilterChip(
                                        selected = isEx,
                                        onClick = {
                                            haptics.tick()
                                            scope.launch {
                                                if (isEx) repo.removeDarkModeRule(activeHost)
                                                else repo.excludeDarkModeHost(activeHost)
                                            }
                                        },
                                        label = { Text("Exclude $activeHost", fontSize = 12.sp) }
                                    )
                                    FilterChip(
                                        selected = isFo,
                                        onClick = {
                                            haptics.tick()
                                            scope.launch {
                                                if (isFo) repo.removeDarkModeRule(activeHost)
                                                else repo.forceDarkModeHost(activeHost)
                                            }
                                        },
                                        label = { Text("Force Dark $activeHost", fontSize = 12.sp) }
                                    )
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                OutlinedTextField(
                                    value = darkRuleInput,
                                    onValueChange = { darkRuleInput = it },
                                    placeholder = { Text("example.com", fontSize = 13.sp) },
                                    singleLine = true,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.weight(1f)
                                )
                                TextButton(
                                    enabled = darkRuleInput.isNotBlank(),
                                    onClick = {
                                        haptics.confirm()
                                        val h = darkRuleInput
                                        darkRuleInput = ""
                                        scope.launch { repo.excludeDarkModeHost(h) }
                                    }
                                ) { Text("Exclude", fontSize = 12.sp, fontWeight = FontWeight.SemiBold) }
                                TextButton(
                                    enabled = darkRuleInput.isNotBlank(),
                                    onClick = {
                                        haptics.confirm()
                                        val h = darkRuleInput
                                        darkRuleInput = ""
                                        scope.launch { repo.forceDarkModeHost(h) }
                                    }
                                ) { Text("Force", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = ext.accentPrimary) }
                            }
                            val allRules = remember(settings.darkModeExcludedHosts, settings.darkModeForcedHosts) {
                                (settings.darkModeExcludedHosts.map { it to false } +
                                    settings.darkModeForcedHosts.map { it to true }).sortedBy { it.first }
                            }
                            allRules.forEach { (host, forced) ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                                        .padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        host,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        if (forced) "Force Dark" else "Excluded",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (forced) ext.accentPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(MaterialTheme.colorScheme.surfaceContainer)
                                            .clickable {
                                                haptics.tick()
                                                scope.launch {
                                                    if (forced) repo.excludeDarkModeHost(host) else repo.forceDarkModeHost(host)
                                                }
                                            }
                                            .padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                    IconButton(
                                        onClick = {
                                            haptics.tap()
                                            scope.launch { repo.removeDarkModeRule(host) }
                                        },
                                        modifier = Modifier.size(30.dp)
                                    ) {
                                        Icon(RonnyIcons.Close, "Remove rule", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(16.dp))
                                    }
                                }
                            }
                        }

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

                // 4. Security & 4-Digit Passcode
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

                // 5. Video Player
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

                // 6. Downloads & Vault (Granular Speed Controls!)
                item {
                    SettingsGroupCard("Downloads & Vault") {
                        SettingSwitchItem(
                            title = "Parallel Downloading",
                            subtitle = "Download multiple queued files simultaneously",
                            checked = settings.parallelDownloadingEnabled,
                            onCheckedChange = { v -> scope.launch { repo.setParallelDownloadingEnabled(v) } }
                        )
                        if (settings.parallelDownloadingEnabled) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp)
                                    .padding(bottom = 12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    "Max Concurrent Downloads",
                                    fontWeight = FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                                        .padding(horizontal = 4.dp, vertical = 2.dp)
                                ) {
                                    IconButton(
                                        enabled = settings.maxConcurrentDownloads > 1,
                                        onClick = {
                                            haptics.tick()
                                            scope.launch { repo.setMaxConcurrentDownloads(settings.maxConcurrentDownloads - 1) }
                                        },
                                        modifier = Modifier.size(32.dp)
                                    ) {
                                        Text("-", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                                    }
                                    Text(
                                        "${settings.maxConcurrentDownloads}",
                                        fontWeight = FontWeight.Bold,
                                        color = ext.accentPrimary,
                                        modifier = Modifier.padding(horizontal = 4.dp)
                                    )
                                    IconButton(
                                        enabled = settings.maxConcurrentDownloads < 5,
                                        onClick = {
                                            haptics.tick()
                                            scope.launch { repo.setMaxConcurrentDownloads(settings.maxConcurrentDownloads + 1) }
                                        },
                                        modifier = Modifier.size(32.dp)
                                    ) {
                                        Text("+", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                                    }
                                }
                            }
                        }
                        HorizontalDivider(color = ext.borderSubtle)
                        SettingSwitchItem(
                            title = "Multi-Threaded Downloading",
                            subtitle = "Split a single file into parallel byte-range chunks with dynamic work-stealing",
                            checked = settings.multiThreadedDownloadingEnabled,
                            onCheckedChange = { v -> scope.launch { repo.setMultiThreadedDownloadingEnabled(v) } }
                        )
                        if (settings.multiThreadedDownloadingEnabled) {
                            Column(modifier = Modifier.padding(horizontal = 16.dp).padding(bottom = 12.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("Threads per File", fontWeight = FontWeight.Medium, color = MaterialTheme.colorScheme.onSurface)
                                    Text("${settings.downloadThreadCount} threads", color = ext.accentPrimary, fontWeight = FontWeight.Bold)
                                }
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
                        }
                        HorizontalDivider(color = ext.borderSubtle)
                        SettingSwitchItem(
                            title = "Show Public Phone Downloads in Folder/Move Menu",
                            subtitle = "OFF by default to prevent accidental moves from Private Vault to public Gallery (explicit Export stays in each file's 3-dot menu)",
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

                // 7. Privacy & Ad-Blocker (Dedicated Whitelist Manager!)
                item {
                    SettingsGroupCard("Privacy & Ad-Blocker") {
                        SettingSwitchItem(
                            title = "Stealth Ad & Tracker Blocker",
                            subtitle = "ON by default • silent 200 OK stubs & anti-adblock detector defuser",
                            checked = settings.adBlockEnabled,
                            leadingIcon = RonnyIcons.ShieldFilled,
                            onCheckedChange = { v -> scope.launch { repo.setAdBlockEnabled(v) } }
                        )
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp)
                                .padding(bottom = 14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    "Whitelisted Sites (${settings.adBlockWhitelistedHosts.size})",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                if (settings.adBlockWhitelistedHosts.isNotEmpty()) {
                                    TextButton(
                                        onClick = {
                                            haptics.tap()
                                            scope.launch { repo.clearAdBlockWhitelist() }
                                            RonnyStatusPillController.show("Ad-blocker whitelist cleared", RonnyIcons.ShieldFilled, StatusPillTone.ACCENT)
                                        },
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                                    ) { Text("Clear All", fontSize = 12.sp) }
                                }
                            }
                            if (activeHost.isNotBlank()) {
                                val whitelisted = activeHost in settings.adBlockWhitelistedHosts
                                FilterChip(
                                    selected = whitelisted,
                                    onClick = {
                                        haptics.tick()
                                        scope.launch { repo.toggleSiteAdBlock(activeHost) }
                                    },
                                    label = {
                                        Text(
                                            if (whitelisted) "Re-enable Ad-Block on $activeHost" else "Whitelist current: $activeHost",
                                            fontSize = 12.sp
                                        )
                                    }
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedTextField(
                                    value = adWhitelistInput,
                                    onValueChange = { adWhitelistInput = it },
                                    placeholder = { Text("Add domain (e.g. site.com)", fontSize = 13.sp) },
                                    singleLine = true,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.weight(1f)
                                )
                                TextButton(
                                    enabled = adWhitelistInput.isNotBlank(),
                                    onClick = {
                                        haptics.confirm()
                                        val h = adWhitelistInput
                                        adWhitelistInput = ""
                                        scope.launch { repo.addAdBlockWhitelistHost(h) }
                                    }
                                ) { Text("Add", fontWeight = FontWeight.Bold, color = ext.accentPrimary) }
                            }
                            settings.adBlockWhitelistedHosts.sorted().forEach { host ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                                        .padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(RonnyIcons.ShieldOff, null, tint = Color(0xFFF87171), modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        host,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    IconButton(
                                        onClick = {
                                            haptics.tap()
                                            scope.launch { repo.removeAdBlockWhitelistHost(host) }
                                        },
                                        modifier = Modifier.size(30.dp)
                                    ) {
                                        Icon(RonnyIcons.Close, "Remove", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(16.dp))
                                    }
                                }
                            }
                        }
                        HorizontalDivider(color = ext.borderSubtle)
                        SettingSwitchItem(
                            title = "Block Pop-ups",
                            subtitle = "ON by default • stops tap-hijack ads & auto-opened redirect windows",
                            checked = settings.blockPopupsEnabled,
                            leadingIcon = RonnyIcons.Shield,
                            onCheckedChange = { v -> scope.launch { repo.setBlockPopupsEnabled(v) } }
                        )
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp)
                                .padding(bottom = 14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    "Allowed Pop-up Sites (${settings.popupAllowedHosts.size})",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                if (settings.popupAllowedHosts.isNotEmpty()) {
                                    TextButton(
                                        onClick = {
                                            haptics.tap()
                                            scope.launch { repo.clearPopupAllowedHosts() }
                                            RonnyStatusPillController.show("Allowed pop-up sites cleared", RonnyIcons.Shield, StatusPillTone.ACCENT)
                                        },
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                                    ) { Text("Clear All", fontSize = 12.sp) }
                                }
                            }
                            if (activeHost.isNotBlank()) {
                                val allowed = activeHost in settings.popupAllowedHosts
                                FilterChip(
                                    selected = allowed,
                                    onClick = {
                                        haptics.tick()
                                        scope.launch {
                                            if (allowed) repo.removePopupAllowedHost(activeHost)
                                            else repo.allowPopupHost(activeHost)
                                        }
                                    },
                                    label = {
                                        Text(
                                            if (allowed) "Block pop-ups again on $activeHost" else "Allow pop-ups on: $activeHost",
                                            fontSize = 12.sp
                                        )
                                    }
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedTextField(
                                    value = popupAllowInput,
                                    onValueChange = { popupAllowInput = it },
                                    placeholder = { Text("Add domain (e.g. bank.com)", fontSize = 13.sp) },
                                    singleLine = true,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.weight(1f)
                                )
                                TextButton(
                                    enabled = popupAllowInput.isNotBlank(),
                                    onClick = {
                                        haptics.confirm()
                                        val h = popupAllowInput
                                        popupAllowInput = ""
                                        scope.launch { repo.allowPopupHost(h) }
                                    }
                                ) { Text("Add", fontWeight = FontWeight.Bold, color = ext.accentPrimary) }
                            }
                            settings.popupAllowedHosts.sorted().forEach { host ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                                        .padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(RonnyIcons.Shield, null, tint = ext.accentPrimary, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        host,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    IconButton(
                                        onClick = {
                                            haptics.tap()
                                            scope.launch { repo.removePopupAllowedHost(host) }
                                        },
                                        modifier = Modifier.size(30.dp)
                                    ) {
                                        Icon(RonnyIcons.Close, "Remove", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(16.dp))
                                    }
                                }
                            }
                        }
                        HorizontalDivider(color = ext.borderSubtle)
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
    var centerX by remember { mutableStateOf(0f) }
    var centerY by remember { mutableStateOf(0f) }

    Row(
        modifier = modifier
            .onGloballyPositioned { coords ->
                val pos = coords.localToWindow(androidx.compose.ui.geometry.Offset.Zero)
                centerX = pos.x + coords.size.width / 2f
                centerY = pos.y + coords.size.height / 2f
            }
            .ronnyPressScale(0.95f)
            .clip(cardShape)
            .background(card)
            .border(
                width = if (selected) 1.75.dp else 0.75.dp,
                color = if (selected) accentRing else outline,
                shape = cardShape
            )
            .clickable {
                com.ronnyapps.ronnybrowser.ui.components.RonnyThemeRevealController.trigger(
                    centerX = centerX,
                    centerY = centerY,
                    targetColor = bg
                )
                onClick()
            }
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
