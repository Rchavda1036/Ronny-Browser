package com.ronnyapps.ronnybrowser.ui.screens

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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ronnyapps.ronnybrowser.data.local.BookmarkEntity
import com.ronnyapps.ronnybrowser.ui.components.RonnyBrandBadge
import com.ronnyapps.ronnybrowser.ui.theme.LocalRonnyColors

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun HomePage(
    isIncognito: Boolean,
    speedDial: List<BookmarkEntity>,
    adBlockEnabled: Boolean,
    onFocusSearch: () -> Unit,
    onOpenUrl: (String) -> Unit,
    onOpenVault: () -> Unit,
    onOpenBookmarks: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenNewPrivateTab: () -> Unit,
    onSaveBookmark: (id: Long, title: String, url: String, folder: String, isSpeedDial: Boolean) -> Unit,
    onDeleteBookmark: (BookmarkEntity) -> Unit
) {
    val ext = LocalRonnyColors.current
    val accent = if (isIncognito) ext.incognitoAccent else ext.accentPrimary
    val bgBase = if (isIncognito) ext.incognitoBg else MaterialTheme.colorScheme.background

    var editingBookmark by remember { mutableStateOf<BookmarkEntity?>(null) }
    var showAddDialog by remember { mutableStateOf(false) }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(bgBase)
            .background(
                Brush.radialGradient(
                    colors = listOf(
                        accent.copy(alpha = if (ext.isAmoled) 0.10f else 0.14f),
                        Color.Transparent
                    ),
                    radius = 900f
                )
            )
    ) {
        val columns = when {
            maxWidth >= 900.dp -> 6
            maxWidth >= 600.dp -> 5
            else -> 4
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp),
            contentPadding = PaddingValues(top = 36.dp, bottom = 120.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            item {
                Column(
                    modifier = Modifier.widthIn(max = 680.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    RonnyBrandBadge(
                        size = 72.dp,
                        primaryColor = ext.accentPrimary,
                        secondaryColor = ext.accentSecondary,
                        isIncognito = isIncognito
                    )
                    Spacer(Modifier.height(14.dp))
                    Text(
                        text = if (isIncognito) "Private Browsing" else "Ronny Browser",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.height(4.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            if (isIncognito) Icons.Rounded.VisibilityOff else Icons.Rounded.Shield,
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = if (isIncognito) {
                                "No history • Cookies wiped on close"
                            } else {
                                if (adBlockEnabled) "Ad-Free • Zero Telemetry • Private Vault" else "Offline-First • Zero Telemetry"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Spacer(Modifier.height(26.dp))

                    // Prominent Google Search Bar
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(56.dp)
                            .clip(RoundedCornerShape(28.dp))
                            .background(ext.surfaceElevated)
                            .border(1.dp, accent.copy(alpha = 0.30f), RoundedCornerShape(28.dp))
                            .clickable(onClick = onFocusSearch)
                            .padding(horizontal = 18.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Rounded.Search,
                            contentDescription = "Search Google",
                            tint = accent,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(Modifier.width(12.dp))
                        Text(
                            text = "Search Google or type URL...",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            style = MaterialTheme.typography.bodyLarge,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Spacer(Modifier.height(20.dp))

                    // Quick Action Pills
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        QuickPill(Icons.Rounded.Lock, "Vault", accent, Modifier.weight(1f), onOpenVault)
                        QuickPill(Icons.Rounded.Bookmark, "Bookmarks", accent, Modifier.weight(1f), onOpenBookmarks)
                        QuickPill(Icons.Rounded.History, "History", accent, Modifier.weight(1f), onOpenHistory)
                        QuickPill(Icons.Rounded.VisibilityOff, "Private", ext.incognitoAccent, Modifier.weight(1f), onOpenNewPrivateTab)
                    }

                    Spacer(Modifier.height(28.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            "Speed Dial",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            "Long-press to edit",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(Modifier.height(14.dp))

                    // Adaptive Grid of Speed Dial Bookmarks + Add Button
                    val tiles: List<BookmarkEntity?> = speedDial + listOf(null)
                    val rows = tiles.chunked(columns)
                    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                        rows.forEach { rowItems ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                rowItems.forEach { bm ->
                                    if (bm != null) {
                                        Column(
                                            modifier = Modifier
                                                .weight(1f)
                                                .clip(RoundedCornerShape(16.dp))
                                                .combinedClickable(
                                                    onClick = { onOpenUrl(bm.url) },
                                                    onLongClick = { editingBookmark = bm }
                                                )
                                                .padding(vertical = 6.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(54.dp)
                                                    .clip(RoundedCornerShape(16.dp))
                                                    .background(Color(bm.faviconColor).copy(alpha = 0.16f))
                                                    .border(
                                                        1.dp,
                                                        Color(bm.faviconColor).copy(alpha = 0.35f),
                                                        RoundedCornerShape(16.dp)
                                                    ),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(
                                                    text = bm.title.take(1).uppercase(),
                                                    color = Color(bm.faviconColor),
                                                    fontWeight = FontWeight.ExtraBold,
                                                    fontSize = 21.sp
                                                )
                                            }
                                            Spacer(Modifier.height(6.dp))
                                            Text(
                                                text = bm.title,
                                                style = MaterialTheme.typography.labelSmall,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                textAlign = TextAlign.Center
                                            )
                                        }
                                    } else {
                                        Column(
                                            modifier = Modifier
                                                .weight(1f)
                                                .clip(RoundedCornerShape(16.dp))
                                                .clickable { showAddDialog = true }
                                                .padding(vertical = 6.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(54.dp)
                                                    .clip(RoundedCornerShape(16.dp))
                                                    .background(ext.surfacePill)
                                                    .border(1.dp, ext.borderSubtle, RoundedCornerShape(16.dp)),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    Icons.Rounded.Add,
                                                    contentDescription = "Add Shortcut",
                                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    modifier = Modifier.size(24.dp)
                                                )
                                            }
                                            Spacer(Modifier.height(6.dp))
                                            Text(
                                                text = "Add",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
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

@Composable
private fun QuickPill(
    icon: ImageVector,
    label: String,
    accent: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val ext = LocalRonnyColors.current
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(ext.surfaceElevated)
            .border(1.dp, ext.borderSubtle, RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Box(
            modifier = Modifier
                .size(30.dp)
                .clip(CircleShape)
                .background(accent.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = label, tint = accent, modifier = Modifier.size(16.dp))
        }
        Text(
            label,
            style = MaterialTheme.typography.labelSmall,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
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
                    Text("Pin to Speed Dial Home", style = MaterialTheme.typography.bodyMedium)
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
