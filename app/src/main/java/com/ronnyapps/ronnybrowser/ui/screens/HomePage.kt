package com.ronnyapps.ronnybrowser.ui.screens

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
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
import androidx.compose.ui.draw.scale
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.SubcomposeAsyncImage
import com.ronnyapps.ronnybrowser.core.SmartUrlUtils
import com.ronnyapps.ronnybrowser.data.local.BookmarkEntity
import com.ronnyapps.ronnybrowser.ui.components.RonnyBrandBadge
import com.ronnyapps.ronnybrowser.ui.theme.LocalRonnyColors

/**
 * Minimal, flagship Chrome / Aloha-style Start Page:
 * 1. Centered crisp Ronny Browser vector logo + wordmark
 * 2. Sleek elevated borderless Search Pill
 * 3. Clean 4-column Speed Dial with real high-res website favicons via Coil (monochrome letter fallback offline)
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun HomePage(
    isIncognito: Boolean,
    speedDial: List<BookmarkEntity>,
    onFocusSearch: () -> Unit,
    onOpenUrl: (String) -> Unit,
    onSaveBookmark: (id: Long, title: String, url: String, folder: String, isSpeedDial: Boolean) -> Unit,
    onDeleteBookmark: (BookmarkEntity) -> Unit
) {
    val ext = LocalRonnyColors.current
    val accent = if (isIncognito) ext.incognitoAccent else ext.accentPrimary
    val bgBase = if (isIncognito) ext.incognitoBg else MaterialTheme.colorScheme.background
    val onBg = if (isIncognito) ext.onIncognitoBg else MaterialTheme.colorScheme.onBackground
    val cardBg = if (isIncognito) ext.incognitoSurface else MaterialTheme.colorScheme.surfaceContainer

    var editingBookmark by remember { mutableStateOf<BookmarkEntity?>(null) }
    var showAddDialog by remember { mutableStateOf(false) }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(bgBase)
    ) {
        val columns = when {
            maxWidth >= 900.dp -> 6
            maxWidth >= 600.dp -> 5
            else -> 4
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 24.dp),
            contentPadding = PaddingValues(top = 64.dp, bottom = 128.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            item {
                Column(
                    modifier = Modifier.widthIn(max = 600.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    RonnyBrandBadge(size = 76.dp)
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
                            Icon(Icons.Rounded.VisibilityOff, null, tint = accent, modifier = Modifier.size(14.dp))
                            Text(
                                "History & cookies wiped on close",
                                style = MaterialTheme.typography.labelSmall,
                                color = accent
                            )
                        }
                    }

                    Spacer(Modifier.height(30.dp))

                    // Sleek elevated borderless Search Pill
                    Surface(
                        color = cardBg,
                        shape = RoundedCornerShape(28.dp),
                        tonalElevation = 2.dp,
                        shadowElevation = if (ext.isDark) 0.dp else 4.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(56.dp)
                            .clip(RoundedCornerShape(28.dp))
                            .clickable(onClick = onFocusSearch)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 20.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Rounded.Search,
                                contentDescription = "Search Google",
                                tint = accent,
                                modifier = Modifier.size(21.dp)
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

                    Spacer(Modifier.height(38.dp))

                    // Minimal 4-column Speed Dial with real high-res favicons
                    val tiles: List<BookmarkEntity?> = speedDial + listOf(null)
                    val rows = tiles.chunked(columns)
                    Column(verticalArrangement = Arrangement.spacedBy(20.dp)) {
                        rows.forEach { rowItems ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                rowItems.forEach { bm ->
                                    if (bm != null) {
                                        SpeedDialTile(
                                            bookmark = bm,
                                            cardBg = cardBg,
                                            onBg = onBg,
                                            modifier = Modifier.weight(1f),
                                            onClick = { onOpenUrl(bm.url) },
                                            onLongClick = { editingBookmark = bm }
                                        )
                                    } else {
                                        Column(
                                            modifier = Modifier
                                                .weight(1f)
                                                .clip(RoundedCornerShape(16.dp))
                                                .clickable { showAddDialog = true }
                                                .padding(vertical = 4.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(56.dp)
                                                    .clip(RoundedCornerShape(16.dp))
                                                    .background(cardBg)
                                                    .border(1.dp, ext.borderSubtle, RoundedCornerShape(16.dp)),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    Icons.Rounded.Add,
                                                    contentDescription = "Add Shortcut",
                                                    tint = onBg.copy(alpha = 0.65f),
                                                    modifier = Modifier.size(24.dp)
                                                )
                                            }
                                            Spacer(Modifier.height(7.dp))
                                            Text(
                                                text = "Add",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = onBg.copy(alpha = 0.72f),
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }
                                repeat(columns - rowItems.size) {
                                    Spacer(Modifier.weight(1f))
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
    cardBg: androidx.compose.ui.graphics.Color,
    onBg: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
    onLongClick: () -> Unit
) {
    val host = remember(bookmark.url) { SmartUrlUtils.extractHost(bookmark.url) }
    val faviconUrl = remember(host) {
        if (host.isNotBlank()) "https://www.google.com/s2/favicons?sz=128&domain=$host" else ""
    }
    var pressed by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.94f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "dial_scale"
    )
    val ext = LocalRonnyColors.current

    Column(
        modifier = modifier
            .scale(scale)
            .clip(RoundedCornerShape(16.dp))
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            )
            .padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(56.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(cardBg)
                .border(1.dp, ext.borderSubtle, RoundedCornerShape(16.dp)),
            contentAlignment = Alignment.Center
        ) {
            if (faviconUrl.isNotBlank()) {
                SubcomposeAsyncImage(
                    model = faviconUrl,
                    contentDescription = bookmark.title,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .size(30.dp)
                        .clip(RoundedCornerShape(8.dp)),
                    loading = {
                        MonochromeLetterFallback(bookmark.title, onBg)
                    },
                    error = {
                        MonochromeLetterFallback(bookmark.title, onBg)
                    }
                )
            } else {
                MonochromeLetterFallback(bookmark.title, onBg)
            }
        }
        Spacer(Modifier.height(7.dp))
        Text(
            text = bookmark.title,
            style = MaterialTheme.typography.labelSmall,
            color = onBg.copy(alpha = 0.88f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun MonochromeLetterFallback(title: String, ink: androidx.compose.ui.graphics.Color) {
    Text(
        text = title.trim().take(1).uppercase().ifBlank { "•" },
        color = ink.copy(alpha = 0.85f),
        fontWeight = FontWeight.Bold,
        fontSize = 20.sp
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
