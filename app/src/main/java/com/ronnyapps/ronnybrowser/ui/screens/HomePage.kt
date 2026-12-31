package com.ronnyapps.ronnybrowser.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.SubcomposeAsyncImage
import com.ronnyapps.ronnybrowser.core.SmartUrlUtils
import com.ronnyapps.ronnybrowser.data.local.BookmarkEntity
import com.ronnyapps.ronnybrowser.data.local.FrequentlyVisitedSite
import com.ronnyapps.ronnybrowser.ui.components.RonnyBrandBadge
import com.ronnyapps.ronnybrowser.ui.icons.RonnyIcons
import com.ronnyapps.ronnybrowser.ui.theme.LocalRonnyColors
import com.ronnyapps.ronnybrowser.ui.theme.LocalRonnyHaptics
import com.ronnyapps.ronnybrowser.ui.theme.RonnyMotion
import com.ronnyapps.ronnybrowser.ui.theme.ronnyPressScale
import com.ronnyapps.ronnybrowser.ui.theme.ronnySpecularBorder

/**
 * Customizable flagship Start Page:
 * - Logo-Only / Minimal mode toggle
 * - Customizable Speed Dial grid density (3..6 columns, unlimited or 1..4 rows)
 * - Toggleable shortcut labels
 * - Toggleable Frequently Visited row below Speed Dial
 * - Long-press multi-select & bulk delete on Speed Dial tiles (keeps Edit for single selection)
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun HomePage(
    isIncognito: Boolean,
    speedDial: List<BookmarkEntity>,
    frequentlyVisited: List<FrequentlyVisitedSite> = emptyList(),
    logoOnlyMode: Boolean = false,
    speedDialColumns: Int = 4,
    speedDialRows: Int = 0,
    showFrequentlyVisited: Boolean = true,
    showShortcutLabels: Boolean = true,
    onFocusSearch: () -> Unit,
    onOpenUrl: (String) -> Unit,
    onSaveBookmark: (id: Long, title: String, url: String, folder: String, isSpeedDial: Boolean) -> Unit,
    onDeleteBookmark: (BookmarkEntity) -> Unit,
    onDeleteBookmarks: (List<BookmarkEntity>) -> Unit = { list -> list.forEach(onDeleteBookmark) }
) {
    val ext = LocalRonnyColors.current
    val haptics = LocalRonnyHaptics.current
    val accent = if (isIncognito) ext.incognitoAccent else ext.accentPrimary
    val bgBase = if (isIncognito) ext.incognitoBg else MaterialTheme.colorScheme.background
    val onBg = if (isIncognito) ext.onIncognitoBg else MaterialTheme.colorScheme.onBackground
    val cardBg = if (isIncognito) ext.incognitoSurface else MaterialTheme.colorScheme.surfaceContainer

    var editingBookmark by remember { mutableStateOf<BookmarkEntity?>(null) }
    var showAddDialog by remember { mutableStateOf(false) }
    var selectedIds by remember { mutableStateOf<Set<Long>>(emptySet()) }
    val multiSelectActive = selectedIds.isNotEmpty()

    val distinctFreq = remember(frequentlyVisited, speedDial) {
        val seenHosts = HashSet<String>()
        frequentlyVisited.filter { entry ->
            val host = SmartUrlUtils.extractHost(entry.url)
            if (host.isBlank() || !seenHosts.add(host)) false else true
        }.take(8)
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(bgBase)
    ) {
        val isWide = maxWidth >= 600.dp
        val columns = speedDialColumns.coerceIn(3, 6)
        val tileSize: Dp = when {
            isWide -> if (columns >= 6) 52.dp else 58.dp
            columns >= 6 -> 42.dp
            columns == 5 -> 48.dp
            columns == 4 -> 54.dp
            else -> 60.dp
        }
        val tileGap: Dp = if (!isWide && columns >= 6) 8.dp else if (!isWide && columns == 5) 10.dp else 14.dp

        val visibleSpeedDial = remember(speedDial, columns, speedDialRows) {
            if (speedDialRows <= 0) speedDial
            else {
                val maxShortcuts = (columns * speedDialRows - 1).coerceAtLeast(1)
                speedDial.take(maxShortcuts)
            }
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = if (!isWide && columns >= 6) 14.dp else 22.dp),
            contentPadding = PaddingValues(top = if (logoOnlyMode) 110.dp else 64.dp, bottom = 128.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            item {
                Column(
                    modifier = Modifier
                        .widthIn(max = 640.dp)
                        .animateContentSize(RonnyMotion.weightedIntSize()),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    RonnyBrandBadge(size = 82.dp)
                    Spacer(Modifier.height(16.dp))
                    Text(
                        text = if (isIncognito) "Private Mode" else "Ronny Browser",
                        style = MaterialTheme.typography.headlineMedium,
                        color = onBg,
                        fontWeight = FontWeight.Bold
                    )

                    if (isIncognito) {
                        Spacer(Modifier.height(8.dp))
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(accent.copy(alpha = 0.14f))
                                .padding(horizontal = 12.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(RonnyIcons.EyeOff, null, tint = accent, modifier = Modifier.size(14.dp))
                            Text(
                                "History & cookies wiped on close",
                                style = MaterialTheme.typography.labelSmall,
                                color = accent
                            )
                        }
                    }

                    Spacer(Modifier.height(30.dp))

                    // Sleek elevated Search Pill with subtle specular hairline rim
                    val searchShape = RoundedCornerShape(28.dp)
                    Surface(
                        color = cardBg,
                        shape = searchShape,
                        tonalElevation = 2.dp,
                        shadowElevation = if (ext.isDark) 0.dp else 4.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 640.dp)
                            .height(56.dp)
                            .clip(searchShape)
                            .ronnySpecularBorder(searchShape, width = 0.75.dp)
                            .clickable(onClick = onFocusSearch)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 20.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                RonnyIcons.Search,
                                contentDescription = "Search Google",
                                tint = accent,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(Modifier.width(12.dp))
                            Text(
                                text = "Search Google or type URL",
                                color = onBg.copy(alpha = 0.56f),
                                style = MaterialTheme.typography.bodyLarge,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    if (!logoOnlyMode) {
                        // Bulk Multi-Delete Action Strip (appears smoothly on long-press)
                        AnimatedVisibility(
                            visible = multiSelectActive,
                            enter = expandVertically(RonnyMotion.weightedIntSize()) + fadeIn(RonnyMotion.ScreenFade),
                            exit = shrinkVertically(RonnyMotion.weightedIntSize()) + fadeOut(RonnyMotion.ScreenFade)
                        ) {
                            val barShape = RoundedCornerShape(16.dp)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 18.dp)
                                    .clip(barShape)
                                    .background(MaterialTheme.colorScheme.surfaceContainer)
                                    .ronnySpecularBorder(barShape, width = 0.75.dp, accentGlow = accent)
                                    .padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                IconButton(
                                    onClick = { haptics.tap(); selectedIds = emptySet() },
                                    modifier = Modifier.size(34.dp)
                                ) {
                                    Icon(RonnyIcons.Close, "Cancel", tint = onBg, modifier = Modifier.size(18.dp))
                                }
                                Text(
                                    "${selectedIds.size} selected",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = onBg,
                                    modifier = Modifier.weight(1f)
                                )
                                if (selectedIds.size == 1) {
                                    val target = visibleSpeedDial.firstOrNull { it.id in selectedIds }
                                        ?: speedDial.firstOrNull { it.id in selectedIds }
                                    if (target != null) {
                                        IconButton(
                                            onClick = {
                                                haptics.tap()
                                                selectedIds = emptySet()
                                                editingBookmark = target
                                            },
                                            modifier = Modifier.size(34.dp)
                                        ) {
                                            Icon(Icons.Rounded.Edit, "Edit", tint = onBg, modifier = Modifier.size(18.dp))
                                        }
                                    }
                                }
                                val allVisibleIds = visibleSpeedDial.map { it.id }.toSet()
                                val allSel = allVisibleIds.isNotEmpty() && allVisibleIds.all { it in selectedIds }
                                TextButton(onClick = {
                                    haptics.tick()
                                    selectedIds = if (allSel) emptySet() else allVisibleIds
                                }) {
                                    Text(if (allSel) "None" else "All", color = accent, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                                }
                                IconButton(
                                    onClick = {
                                        val toRemove = speedDial.filter { it.id in selectedIds }
                                        haptics.confirm()
                                        onDeleteBookmarks(toRemove)
                                        selectedIds = emptySet()
                                    },
                                    modifier = Modifier.size(34.dp)
                                ) {
                                    Icon(RonnyIcons.Trash, "Delete Selected", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                                }
                            }
                        }

                        Spacer(Modifier.height(if (multiSelectActive) 16.dp else 34.dp))

                        // Customizable Speed Dial Grid
                        val tiles: List<BookmarkEntity?> = if (multiSelectActive) visibleSpeedDial else visibleSpeedDial + listOf(null)
                        val rows = tiles.chunked(columns)
                        Column(verticalArrangement = Arrangement.spacedBy(if (showShortcutLabels) 18.dp else 14.dp)) {
                            rows.forEach { rowItems ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(tileGap)
                                ) {
                                    rowItems.forEach { bm ->
                                        if (bm != null) {
                                            val isSelected = bm.id in selectedIds
                                            SpeedDialTile(
                                                bookmark = bm,
                                                cardBg = cardBg,
                                                onBg = onBg,
                                                accent = accent,
                                                tileSize = tileSize,
                                                showLabel = showShortcutLabels,
                                                selected = isSelected,
                                                modifier = Modifier.weight(1f),
                                                onClick = {
                                                    if (multiSelectActive) {
                                                        haptics.tick()
                                                        selectedIds = if (isSelected) selectedIds - bm.id else selectedIds + bm.id
                                                    } else {
                                                        onOpenUrl(bm.url)
                                                    }
                                                },
                                                onLongClick = {
                                                    haptics.tap()
                                                    selectedIds = if (isSelected) selectedIds - bm.id else selectedIds + bm.id
                                                }
                                            )
                                        } else {
                                            val tileShape = RoundedCornerShape((tileSize * 0.28f).coerceIn(12.dp, 16.dp))
                                            Column(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .ronnyPressScale()
                                                    .clip(tileShape)
                                                    .clickable { showAddDialog = true }
                                                    .padding(vertical = 4.dp),
                                                horizontalAlignment = Alignment.CenterHorizontally
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(tileSize)
                                                        .clip(tileShape)
                                                        .background(cardBg)
                                                        .ronnySpecularBorder(tileShape, width = 0.75.dp),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Icon(
                                                        RonnyIcons.Plus,
                                                        contentDescription = "Add Shortcut",
                                                        tint = onBg.copy(alpha = 0.65f),
                                                        modifier = Modifier.size((tileSize * 0.42f).coerceIn(18.dp, 24.dp))
                                                    )
                                                }
                                                if (showShortcutLabels) {
                                                    Spacer(Modifier.height(6.dp))
                                                    Text(
                                                        text = "Add",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = onBg.copy(alpha = 0.72f),
                                                        maxLines = 1
                                                    )
                                                }
                                            }
                                        }
                                    }
                                    repeat(columns - rowItems.size) {
                                        Spacer(Modifier.weight(1f))
                                    }
                                }
                            }
                        }

                        // Frequently Visited Sites Row
                        if (showFrequentlyVisited && !isIncognito && distinctFreq.isNotEmpty()) {
                            Spacer(Modifier.height(34.dp))
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        RonnyIcons.History,
                                        null,
                                        tint = onBg.copy(alpha = 0.55f),
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = "Frequently Visited",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = onBg.copy(alpha = 0.68f)
                                    )
                                }
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                                ) {
                                    distinctFreq.forEach { site ->
                                        val host = remember(site.url) { SmartUrlUtils.extractHost(site.url) }
                                        val label = site.title.ifBlank { host.substringBefore('.') }
                                        val faviconUrl = remember(host) {
                                            if (host.isNotBlank()) "https://www.google.com/s2/favicons?sz=128&domain=$host" else ""
                                        }
                                        val itemShape = RoundedCornerShape(14.dp)
                                        Column(
                                            modifier = Modifier
                                                .width(62.dp)
                                                .ronnyPressScale()
                                                .clip(itemShape)
                                                .clickable { onOpenUrl(site.url) }
                                                .padding(vertical = 4.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(46.dp)
                                                    .clip(itemShape)
                                                    .background(cardBg)
                                                    .ronnySpecularBorder(itemShape, width = 0.75.dp),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                if (faviconUrl.isNotBlank()) {
                                                    SubcomposeAsyncImage(
                                                        model = faviconUrl,
                                                        contentDescription = label,
                                                        contentScale = ContentScale.Fit,
                                                        modifier = Modifier.size(24.dp).clip(RoundedCornerShape(6.dp)),
                                                        loading = { MonochromeLetterFallback(label, onBg) },
                                                        error = { MonochromeLetterFallback(label, onBg) }
                                                    )
                                                } else {
                                                    MonochromeLetterFallback(label, onBg)
                                                }
                                            }
                                            if (showShortcutLabels) {
                                                Spacer(Modifier.height(5.dp))
                                                Text(
                                                    text = label,
                                                    fontSize = 10.5.sp,
                                                    color = onBg.copy(alpha = 0.78f),
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    textAlign = TextAlign.Center
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        BookmarkEditDialog(
            initial = null,
            onDismiss = { showAddDialog = false },
            onSave = { title, url, folder, pin ->
                onSaveBookmark(0L, title, url, folder, pin)
                showAddDialog = false
            },
            onDelete = null
        )
    }

    editingBookmark?.let { target ->
        BookmarkEditDialog(
            initial = target,
            onDismiss = { editingBookmark = null },
            onSave = { title, url, folder, pin ->
                onSaveBookmark(target.id, title, url, folder, pin)
                editingBookmark = null
            },
            onDelete = {
                onDeleteBookmark(target)
                editingBookmark = null
            }
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun SpeedDialTile(
    bookmark: BookmarkEntity,
    cardBg: Color,
    onBg: Color,
    accent: Color,
    tileSize: Dp,
    showLabel: Boolean,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
    onLongClick: () -> Unit
) {
    val host = remember(bookmark.url) { SmartUrlUtils.extractHost(bookmark.url) }
    val faviconUrl = remember(host) {
        if (host.isNotBlank()) "https://www.google.com/s2/favicons?sz=128&domain=$host" else ""
    }
    val tileShape = RoundedCornerShape((tileSize * 0.28f).coerceIn(12.dp, 16.dp))
    val iconSize = (tileSize * 0.54f).coerceIn(22.dp, 30.dp)

    Column(
        modifier = modifier
            .ronnyPressScale()
            .clip(tileShape)
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            )
            .padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier.size(tileSize),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(tileShape)
                    .background(if (selected) accent.copy(alpha = 0.16f) else cardBg)
                    .then(
                        if (selected) Modifier.border(2.dp, accent, tileShape)
                        else Modifier.ronnySpecularBorder(tileShape, width = 0.75.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                if (faviconUrl.isNotBlank()) {
                    SubcomposeAsyncImage(
                        model = faviconUrl,
                        contentDescription = bookmark.title,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .size(iconSize)
                            .clip(RoundedCornerShape(8.dp)),
                        loading = { MonochromeLetterFallback(bookmark.title, onBg) },
                        error = { MonochromeLetterFallback(bookmark.title, onBg) }
                    )
                } else {
                    MonochromeLetterFallback(bookmark.title, onBg)
                }
            }
            if (selected) {
                Icon(
                    RonnyIcons.CheckCircle,
                    "Selected",
                    tint = accent,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(2.dp)
                        .size(18.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surface)
                )
            }
        }
        if (showLabel) {
            Spacer(Modifier.height(6.dp))
            Text(
                text = bookmark.title,
                style = MaterialTheme.typography.labelSmall,
                color = onBg.copy(alpha = 0.88f),
                fontSize = if (tileSize <= 44.dp) 10.sp else 11.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun MonochromeLetterFallback(title: String, ink: Color) {
    Text(
        text = title.trim().take(1).uppercase().ifBlank { "•" },
        color = ink.copy(alpha = 0.85f),
        fontWeight = FontWeight.Bold,
        fontSize = 18.sp
    )
}

@Composable
fun BookmarkEditDialog(
    initial: BookmarkEntity?,
    onDismiss: () -> Unit,
    onSave: (title: String, url: String, folder: String, isSpeedDial: Boolean) -> Unit,
    onDelete: (() -> Unit)? = null
) {
    var title by remember { mutableStateOf(initial?.title.orEmpty()) }
    var url by remember { mutableStateOf(initial?.url.orEmpty()) }
    var folder by remember { mutableStateOf(initial?.folder ?: "Favorites") }
    var isSpeedDial by remember { mutableStateOf(initial?.isSpeedDial ?: true) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Add Bookmark" else "Edit Bookmark") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Title") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = url,
                    onValueChange = { url = it },
                    label = { Text("URL") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = folder,
                    onValueChange = { folder = it },
                    label = { Text("Folder") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.clickable { isSpeedDial = !isSpeedDial }
                ) {
                    Checkbox(checked = isSpeedDial, onCheckedChange = { isSpeedDial = it })
                    Text("Pin to Speed Dial", style = MaterialTheme.typography.bodyMedium)
                }
            }
        },
        dismissButton = {
            Row {
                if (onDelete != null) {
                    TextButton(onClick = onDelete) {
                        Text("Delete", color = MaterialTheme.colorScheme.error)
                    }
                }
                TextButton(onClick = onDismiss) { Text("Cancel") }
            }
        },
        confirmButton = {
            TextButton(
                enabled = url.isNotBlank(),
                onClick = { onSave(title, url, folder, isSpeedDial) }
            ) {
                Text("Save", fontWeight = FontWeight.Bold)
            }
        }
    )
}
