package com.ronnyapps.ronnybrowser.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.ronnyapps.ronnybrowser.browser.BrowserTabState
import com.ronnyapps.ronnybrowser.core.SmartUrlUtils
import com.ronnyapps.ronnybrowser.ui.components.RonnyBrandBadge
import com.ronnyapps.ronnybrowser.ui.icons.RonnyIcons
import com.ronnyapps.ronnybrowser.ui.theme.LocalRonnyColors
import com.ronnyapps.ronnybrowser.ui.theme.LocalRonnyHaptics
import com.ronnyapps.ronnybrowser.ui.theme.contrastInkFor
import com.ronnyapps.ronnybrowser.ui.theme.ronnyPressScale
import com.ronnyapps.ronnybrowser.ui.theme.ronnySpecularBorder
import java.io.File

@Composable
fun TabSwitcherOverlay(
    tabs: List<BrowserTabState>,
    activeTabId: String,
    initialIncognitoMode: Boolean,
    onSelectTab: (String) -> Unit,
    onCloseTab: (String) -> Unit,
    onNewTab: (Boolean) -> Unit,
    onCloseAll: (Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    val ext = LocalRonnyColors.current
    val haptics = LocalRonnyHaptics.current
    var showIncognito by remember { mutableStateOf(initialIncognitoMode) }
    var confirmCloseAll by remember { mutableStateOf(false) }
    val normalTabs = remember(tabs) { tabs.filter { !it.isIncognito } }
    val privateTabs = remember(tabs) { tabs.filter { it.isIncognito } }
    val displayed = if (showIncognito) privateTabs else normalTabs
    val accent = if (showIncognito) ext.incognitoAccent else ext.accentPrimary
    val onAccent = remember(accent) { contrastInkFor(accent) }
    val bg = if (showIncognito) ext.incognitoBg else MaterialTheme.colorScheme.background
    val cardBg = if (showIncognito) ext.incognitoSurface else MaterialTheme.colorScheme.surfaceContainer
    val onBg = if (showIncognito) ext.onIncognitoBg else MaterialTheme.colorScheme.onBackground

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(bg)
    ) {
        val gridCols = when {
            maxWidth >= 840.dp -> 4
            maxWidth >= 600.dp -> 3
            else -> 2
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
        ) {
            // Top Header: Segmented Normal/Private pill + Close All + Done
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(24.dp))
                        .background(cardBg)
                        .ronnySpecularBorder(RoundedCornerShape(24.dp), width = 0.75.dp)
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    SegmentTabButton(
                        label = "Tabs (${normalTabs.size})",
                        selected = !showIncognito,
                        accent = ext.accentPrimary,
                        inactiveInk = onBg.copy(alpha = 0.65f),
                        onClick = {
                            haptics.tick()
                            showIncognito = false
                        }
                    )
                    SegmentTabButton(
                        label = "Private (${privateTabs.size})",
                        selected = showIncognito,
                        accent = ext.incognitoAccent,
                        inactiveInk = onBg.copy(alpha = 0.65f),
                        icon = RonnyIcons.EyeOff,
                        onClick = {
                            haptics.tick()
                            showIncognito = true
                        }
                    )
                }

                Spacer(Modifier.weight(1f))

                if (displayed.isNotEmpty()) {
                    TextButton(
                        onClick = {
                            haptics.tap()
                            confirmCloseAll = true
                        },
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text(
                            if (showIncognito) "Wipe All" else "Close All",
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.error,
                            maxLines = 1
                        )
                    }
                }

                IconButton(
                    onClick = { haptics.tap(); onDismiss() },
                    modifier = Modifier.size(34.dp)
                ) {
                    Icon(RonnyIcons.Close, "Done", tint = onBg, modifier = Modifier.size(20.dp))
                }
            }

            if (displayed.isEmpty()) {
                Box(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(32.dp)) {
                        Icon(
                            if (showIncognito) RonnyIcons.EyeOff else Icons.Rounded.Language,
                            contentDescription = null,
                            tint = accent.copy(alpha = 0.72f),
                            modifier = Modifier.size(48.dp)
                        )
                        Spacer(Modifier.height(10.dp))
                        Text(
                            if (showIncognito) "No Private Tabs Open" else "No Tabs Open",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = onBg
                        )
                        if (showIncognito) {
                            Spacer(Modifier.height(4.dp))
                            Text(
                                "Private tabs never save history and wipe cookies on close",
                                style = MaterialTheme.typography.bodyMedium,
                                color = onBg.copy(alpha = 0.62f)
                            )
                        }
                    }
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(gridCols),
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(displayed, key = { it.id }) { tab ->
                        val isActive = tab.id == activeTabId
                        val cardShape = RoundedCornerShape(18.dp)
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(0.76f)
                                .ronnyPressScale(0.95f)
                                .clip(cardShape)
                                .background(cardBg)
                                .then(
                                    if (isActive) Modifier.border(2.dp, accent, cardShape)
                                    else Modifier.ronnySpecularBorder(cardShape, width = 0.75.dp)
                                )
                                .clickable {
                                    haptics.tap()
                                    onSelectTab(tab.id)
                                    onDismiss()
                                }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(if (isActive) accent.copy(alpha = 0.14f) else onBg.copy(alpha = 0.04f))
                                    .padding(start = 10.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    if (tab.isIncognito) RonnyIcons.EyeOff else Icons.Rounded.Language,
                                    contentDescription = null,
                                    tint = accent,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = tab.title.ifBlank { "New Tab" },
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = onBg,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(
                                    onClick = { haptics.tap(); onCloseTab(tab.id) },
                                    modifier = Modifier.size(28.dp)
                                ) {
                                    Icon(RonnyIcons.Close, "Close tab", tint = onBg.copy(alpha = 0.72f), modifier = Modifier.size(15.dp))
                                }
                            }

                            Box(
                                modifier = Modifier.weight(1f).fillMaxWidth().background(bg),
                                contentAlignment = Alignment.Center
                            ) {
                                // Unique timestamped thumbnail path prevents stale Coil cache hits
                                val thumbFile = tab.thumbnailPath?.let { File(it) }
                                if (thumbFile != null && thumbFile.exists() && !tab.isIncognito && !SmartUrlUtils.isHomeUrl(tab.url)) {
                                    AsyncImage(
                                        model = thumbFile,
                                        contentDescription = null,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                } else {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        modifier = Modifier.padding(12.dp)
                                    ) {
                                        RonnyBrandBadge(size = 44.dp)
                                        Spacer(Modifier.height(8.dp))
                                        Text(
                                            text = if (SmartUrlUtils.isHomeUrl(tab.url)) "Start Page"
                                            else SmartUrlUtils.extractDisplayUrl(tab.url),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = onBg.copy(alpha = 0.62f),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Bottom New Tab Bar (Close All moved cleanly to Top Header!)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Brush.verticalGradient(listOf(Color.Transparent, cardBg.copy(alpha = 0.96f))))
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(
                    onClick = {
                        haptics.tap()
                        onNewTab(showIncognito)
                        onDismiss()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = onAccent),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Icon(
                        if (showIncognito) RonnyIcons.EyeOff else RonnyIcons.Plus,
                        null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(if (showIncognito) "New Private Tab" else "New Tab", fontWeight = FontWeight.Bold)
                }
            }
        }
    }

    if (confirmCloseAll) {
        AlertDialog(
            onDismissRequest = { confirmCloseAll = false },
            title = { Text(if (showIncognito) "Wipe all private tabs?" else "Close all tabs?") },
            text = {
                Text(
                    if (showIncognito) "Closes all ${privateTabs.size} private tab(s) and clears private cookies & site data."
                    else "Closes all ${normalTabs.size} tab(s) and opens a fresh Home tab."
                )
            },
            dismissButton = {
                TextButton(onClick = { confirmCloseAll = false }) { Text("Cancel") }
            },
            confirmButton = {
                TextButton(onClick = {
                    confirmCloseAll = false
                    haptics.confirm()
                    onCloseAll(showIncognito)
                    onDismiss()
                }) {
                    Text(
                        if (showIncognito) "Wipe All" else "Close All",
                        color = MaterialTheme.colorScheme.error,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        )
    }
}

@Composable
private fun SegmentTabButton(
    label: String,
    selected: Boolean,
    accent: Color,
    inactiveInk: Color,
    icon: androidx.compose.ui.graphics.vector.ImageVector? = null,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(20.dp))
            .background(if (selected) accent.copy(alpha = 0.18f) else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        if (icon != null) {
            Icon(icon, null, tint = if (selected) accent else inactiveInk, modifier = Modifier.size(14.dp))
        }
        Text(
            label,
            fontSize = 12.5.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (selected) accent else inactiveInk,
            maxLines = 1
        )
    }
}
