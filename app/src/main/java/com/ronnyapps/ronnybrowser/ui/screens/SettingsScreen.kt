package com.ronnyapps.ronnybrowser.ui.screens

import android.widget.Toast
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Shield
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
import androidx.compose.ui.unit.dp
import com.ronnyapps.ronnybrowser.BuildConfig
import com.ronnyapps.ronnybrowser.RonnyBrowserApp
import com.ronnyapps.ronnybrowser.core.FormatUtils
import com.ronnyapps.ronnybrowser.data.repository.AccentPreset
import com.ronnyapps.ronnybrowser.data.repository.BrowserSettings
import com.ronnyapps.ronnybrowser.data.repository.ThemeMode
import com.ronnyapps.ronnybrowser.ui.theme.LocalRonnyColors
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
    val scope = rememberCoroutineScope()

    var vaultSize by remember { mutableStateOf(0L) }
    var tempSize by remember { mutableStateOf(0L) }
    var showHomeDialog by remember { mutableStateOf(false) }
    var showClearConfirm by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        vaultSize = app.vaultStorage.computeVaultUsageBytes()
        tempSize = app.vaultStorage.computeTempUsageBytes()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
            }
            Text("Settings", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        }

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .navigationBarsPadding(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // General
            item {
                SettingsGroupCard("General") {
                    SettingRowItem(
                        title = "Search Engine",
                        subtitle = "Google (Default, no telemetry)"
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
                                Toast.makeText(context, "Cleared ad-blocker whitelist", Toast.LENGTH_SHORT).show()
                            }
                        )
                    }
                }
            }

            // Appearance
            item {
                SettingsGroupCard("Appearance") {
                    Text(
                        "Theme Mode",
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 16.dp)
                            .padding(bottom = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ThemeMode.entries.forEach { mode ->
                            FilterChip(
                                selected = settings.themeMode == mode,
                                onClick = { scope.launch { repo.setThemeMode(mode) } },
                                label = { Text(mode.label) }
                            )
                        }
                    }

                    HorizontalDivider(color = ext.borderSubtle)

                    Text(
                        "Accent Color",
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .padding(bottom = 14.dp),
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        AccentPreset.entries.forEach { preset ->
                            val selected = settings.accentPreset == preset
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(Color(preset.primaryHex))
                                    .border(
                                        width = if (selected) 3.dp else 1.dp,
                                        color = if (selected) MaterialTheme.colorScheme.onBackground else Color.White.copy(alpha = 0.2f),
                                        shape = CircleShape
                                    )
                                    .clickable { scope.launch { repo.setAccentPreset(preset) } },
                                contentAlignment = Alignment.Center
                            ) {
                                if (selected) {
                                    Icon(Icons.Rounded.Check, null, tint = Color(0xFF04070E), modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }

                    HorizontalDivider(color = ext.borderSubtle)

                    SettingSwitchItem(
                        title = "Force Dark Mode on Webpages",
                        subtitle = "Darkens bright websites while preserving videos & images",
                        checked = settings.forceDarkWebpages,
                        onCheckedChange = { v -> scope.launch { repo.setForceDarkWebpages(v) } }
                    )

                    HorizontalDivider(color = ext.borderSubtle)

                    SettingSwitchItem(
                        title = "Auto-Hide Bottom Bar",
                        subtitle = "Hides navigation bar smoothly while scrolling down",
                        checked = settings.bottomBarAutoHide,
                        onCheckedChange = { v -> scope.launch { repo.setBottomBarAutoHide(v) } }
                    )
                }
            }

            // Video Player
            item {
                SettingsGroupCard("Video Player") {
                    Text(
                        "Double-Tap Seek Interval",
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .padding(bottom = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(5, 10, 15).forEach { sec ->
                            FilterChip(
                                selected = settings.seekIntervalSeconds == sec,
                                onClick = { scope.launch { repo.setSeekIntervalSeconds(sec) } },
                                label = { Text("${sec}s") }
                            )
                        }
                    }
                    HorizontalDivider(color = ext.borderSubtle)
                    SettingSwitchItem(
                        title = "Auto-Open Native Player",
                        subtitle = "Open direct video links directly in Ronny Player",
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

            // Downloads & Vault (with MANDATORY SAFETY TOGGLE!)
            item {
                SettingsGroupCard("Downloads & Vault") {
                    Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Max Concurrent Downloads", fontWeight = FontWeight.Medium)
                            Text("${settings.maxConcurrentDownloads}", color = ext.accentPrimary, fontWeight = FontWeight.Bold)
                        }
                        Slider(
                            value = settings.maxConcurrentDownloads.toFloat(),
                            onValueChange = { v -> scope.launch { repo.setMaxConcurrentDownloads(v.toInt()) } },
                            valueRange = 1f..5f,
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
                        subtitle = "OFF by default to prevent accidentally moving private Vault videos to public Gallery storage",
                        checked = settings.showPublicDownloadsInMenus,
                        onCheckedChange = { v -> scope.launch { repo.setShowPublicDownloadsInMenus(v) } }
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
                            Toast.makeText(context, "Cleared temporary download fragments", Toast.LENGTH_SHORT).show()
                        }
                    )
                }
            }

            // Privacy
            item {
                SettingsGroupCard("Privacy & Data") {
                    SettingRowItem(
                        title = "Clear Browsing History, Cache & Cookies",
                        subtitle = "Does not affect your Private Vault files",
                        trailingIcon = Icons.Rounded.DeleteSweep,
                        onClick = { showClearConfirm = true }
                    )
                    HorizontalDivider(color = ext.borderSubtle)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(Icons.Rounded.Shield, null, tint = ext.accentPrimary, modifier = Modifier.size(20.dp))
                        Text(
                            "Offline-first promise: No VPN, no cloud sync, no telemetry, no analytics, no ads.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // About
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Rounded.Lock, null, tint = ext.accentPrimary, modifier = Modifier.size(16.dp))
                        Text(
                            "Ronny Browser v${BuildConfig.VERSION_NAME}",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Text(
                        "by Ronny Apps • Package com.ronnyapps.ronnybrowser",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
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
                    Toast.makeText(context, "Browsing data cleared", Toast.LENGTH_SHORT).show()
                }) { Text("Clear All", color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold) }
            }
        )
    }
}

@Composable
private fun SettingsGroupCard(
    title: String,
    content: @Composable () -> Unit
) {
    val ext = LocalRonnyColors.current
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
                .clip(RoundedCornerShape(18.dp))
                .background(ext.surfaceElevated)
                .border(1.dp, ext.borderSubtle, RoundedCornerShape(18.dp))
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
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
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
    onCheckedChange: (Boolean) -> Unit
) {
    val ext = LocalRonnyColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
            Spacer(Modifier.height(2.dp))
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(Modifier.width(12.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedTrackColor = ext.accentPrimary,
                checkedThumbColor = Color(0xFF04070E)
            )
        )
    }
}
