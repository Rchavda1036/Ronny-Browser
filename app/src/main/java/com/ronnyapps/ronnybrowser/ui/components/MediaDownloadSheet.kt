package com.ronnyapps.ronnybrowser.ui.components

import androidx.compose.animation.animateContentSize

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Audiotrack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ronnyapps.ronnybrowser.core.FormatUtils
import com.ronnyapps.ronnybrowser.data.local.TagEntity
import com.ronnyapps.ronnybrowser.data.local.VaultFolderEntity
import com.ronnyapps.ronnybrowser.media.DetectedMedia
import com.ronnyapps.ronnybrowser.media.HlsParser
import com.ronnyapps.ronnybrowser.media.HlsQualityOption
import com.ronnyapps.ronnybrowser.media.MediaKind
import com.ronnyapps.ronnybrowser.media.MediaSniffer
import com.ronnyapps.ronnybrowser.ui.theme.LocalRonnyColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MediaDownloadSheet(
    detectedMedia: List<DetectedMedia>,
    drmDetectedOnPage: Boolean,
    vaultFolders: List<VaultFolderEntity>,
    availableTags: List<TagEntity> = emptyList(),
    showPublicDownloadsOption: Boolean,
    onDismiss: () -> Unit,
    onPlayInNativePlayer: (media: DetectedMedia, streamUrl: String) -> Unit,
    onStartDownload: (
        media: DetectedMedia,
        streamUrl: String,
        title: String,
        qualityLabel: String,
        folderId: Long?,
        estimatedSizeBytes: Long,
        durationMs: Long,
        initialTagIds: Set<Long>
    ) -> Unit
) {
    val ext = LocalRonnyColors.current
    val haptics = com.ronnyapps.ronnybrowser.ui.theme.LocalRonnyHaptics.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var selectedMedia by remember(detectedMedia) {
        mutableStateOf(detectedMedia.firstOrNull { !it.isDrmProtected } ?: detectedMedia.firstOrNull())
    }
    var fileName by remember(selectedMedia?.id) {
        mutableStateOf(selectedMedia?.title ?: "Video")
    }
    var selectedFolderId by remember { mutableStateOf<Long?>(vaultFolders.firstOrNull()?.id) }
    var selectedTagIds by remember { mutableStateOf<Set<Long>>(emptySet()) }
    var hlsQualities by remember { mutableStateOf<List<HlsQualityOption>>(emptyList()) }
    var selectedQuality by remember { mutableStateOf<HlsQualityOption?>(null) }
    var loadingMeta by remember { mutableStateOf(false) }
    var metaError by remember { mutableStateOf<String?>(null) }
    var probedSizeBytes by remember { mutableStateOf(0L) }

    LaunchedEffect(selectedMedia?.id) {
        val m = selectedMedia ?: return@LaunchedEffect
        hlsQualities = emptyList()
        selectedQuality = null
        metaError = null
        probedSizeBytes = m.contentLengthBytes

        if (m.isDrmProtected) {
            metaError = "DRM-protected stream cannot be downloaded offline."
            return@LaunchedEffect
        }

        loadingMeta = true
        if (m.kind == MediaKind.HLS) {
            val result = HlsParser.inspectPlaylist(m.url, m.headers)
            if (result.isDrmProtected) {
                metaError = result.errorMessage ?: "DRM-protected HLS stream."
            } else if (result.qualities.isNotEmpty()) {
                hlsQualities = result.qualities
                selectedQuality = result.qualities.first()
            } else {
                metaError = result.errorMessage
            }
        } else if (m.kind == MediaKind.VIDEO_DIRECT || m.kind == MediaKind.AUDIO_DIRECT) {
            val size = withContext(Dispatchers.IO) {
                MediaSniffer.probeContentLength(m.url, m.headers)
            }
            if (size > 0L) probedSizeBytes = size
        }
        loadingMeta = false
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        sheetMaxWidth = 480.dp,
        scrimColor = androidx.compose.ui.graphics.Color.Black.copy(alpha = if (ext.isDark) 0.45f else 0.32f),
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
        contentColor = MaterialTheme.colorScheme.onSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .navigationBarsPadding()
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        "Page Media (${detectedMedia.size})",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        "Saves strictly to your Private Vault",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Icon(Icons.Rounded.Lock, null, tint = ext.accentPrimary, modifier = Modifier.size(22.dp))
            }

            Spacer(Modifier.height(14.dp))

            if (detectedMedia.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                        .padding(20.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        if (drmDetectedOnPage) {
                            "This page uses DRM-protected streaming (Widevine/EME), which cannot be downloaded."
                        } else {
                            "No downloadable streams detected yet. Start playing the video and check again."
                        },
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
                Spacer(Modifier.height(20.dp))
                return@Column
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(if (detectedMedia.size == 1) 78.dp else 156.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(detectedMedia, key = { it.id }) { item ->
                    val isSelected = selectedMedia?.id == item.id
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(
                                if (isSelected) ext.accentPrimary.copy(alpha = 0.14f)
                                else MaterialTheme.colorScheme.surfaceContainerHigh
                            )
                            .border(
                                width = if (isSelected) 1.5.dp else 1.dp,
                                color = if (isSelected) ext.accentPrimary else ext.borderSubtle,
                                shape = RoundedCornerShape(14.dp)
                            )
                            .clickable {
                                haptics.tick()
                                selectedMedia = item
                            }
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(ext.accentPrimary.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                if (item.isAudio) Icons.Rounded.Audiotrack else Icons.Rounded.Videocam,
                                null,
                                tint = ext.accentPrimary,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                item.title,
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    item.formatBadge,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = ext.accentPrimary,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(ext.accentPrimary.copy(alpha = 0.14f))
                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                                if (item.resolutionLabel.isNotBlank()) {
                                    Text(
                                        item.resolutionLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                if (item.durationMs > 0L) {
                                    Text(
                                        FormatUtils.formatDuration(item.durationMs),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                if (item.isDrmProtected) {
                                    Text(
                                        "DRM",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.error
                                    )
                                }
                            }
                        }
                        if (isSelected) {
                            Icon(Icons.Rounded.CheckCircle, null, tint = ext.accentPrimary, modifier = Modifier.size(20.dp))
                        }
                    }
                }
            }

            if (loadingMeta) {
                Row(
                    modifier = Modifier.padding(vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = ext.accentPrimary)
                    Text("Inspecting qualities & file size...", style = MaterialTheme.typography.bodyMedium)
                }
            } else if (metaError != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 10.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.error.copy(alpha = 0.12f))
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Rounded.Shield, null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                    Text(metaError!!, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error)
                }
            } else if (hlsQualities.isNotEmpty()) {
                Spacer(Modifier.height(10.dp))
                Text("Select Quality", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface)
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    hlsQualities.forEach { q ->
                        val sizeStr = if (q.estimatedSizeBytes > 0L) " • ~${FormatUtils.formatBytes(q.estimatedSizeBytes)}" else ""
                        FilterChip(
                            selected = selectedQuality?.id == q.id,
                            onClick = {
                                haptics.tick()
                                selectedQuality = q
                            },
                            label = { Text("${q.label}$sizeStr", maxLines = 1) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = ext.accentPrimary.copy(alpha = 0.2f),
                                selectedLabelColor = ext.accentPrimary
                            )
                        )
                    }
                }
            } else if (probedSizeBytes > 0L) {
                Spacer(Modifier.height(8.dp))
                Text(
                    "Estimated Size: ${FormatUtils.formatBytes(probedSizeBytes)}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(Modifier.height(10.dp))

            OutlinedTextField(
                value = fileName,
                onValueChange = { fileName = it },
                label = { Text("File name") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(Modifier.height(12.dp))

            Text("Vault Folder", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface)
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                vaultFolders.forEach { folder ->
                    FilterChip(
                        selected = selectedFolderId == folder.id,
                        onClick = {
                            haptics.tick()
                            selectedFolderId = folder.id
                        },
                        leadingIcon = { Icon(Icons.Rounded.Folder, null, modifier = Modifier.size(16.dp)) },
                        label = { Text(folder.name) }
                    )
                }
                FilterChip(
                    selected = selectedFolderId == null,
                    onClick = {
                        haptics.tick()
                        selectedFolderId = null
                    },
                    label = { Text("Unfiled Vault") }
                )
                if (showPublicDownloadsOption) {
                    FilterChip(
                        selected = false,
                        enabled = false,
                        onClick = {},
                        leadingIcon = { Icon(Icons.Rounded.Public, null, modifier = Modifier.size(16.dp)) },
                        label = { Text("Export via Vault") }
                    )
                }
            }

            if (availableTags.isNotEmpty()) {
                Spacer(Modifier.height(10.dp))
                Text("Tags (Optional)", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface)
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    availableTags.forEach { tag ->
                        val isSel = tag.id in selectedTagIds
                        val tagColor = com.ronnyapps.ronnybrowser.ui.screens.parseTagColor(tag.colorHex, ext.accentPrimary)
                        FilterChip(
                            selected = isSel,
                            onClick = {
                                haptics.tick()
                                selectedTagIds = if (isSel) selectedTagIds - tag.id else selectedTagIds + tag.id
                            },
                            label = { Text(tag.name) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = tagColor.copy(alpha = 0.2f),
                                selectedLabelColor = MaterialTheme.colorScheme.onSurface
                            )
                        )
                    }
                }
            }

            Spacer(Modifier.height(16.dp))

            val activeMedia = selectedMedia
            val finalUrl = selectedQuality?.streamUrl ?: activeMedia?.url.orEmpty()
            val canDownload = activeMedia != null && !activeMedia.isDrmProtected &&
                selectedQuality?.isDrmProtected != true && activeMedia.kind != MediaKind.DASH

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = { if (activeMedia != null) onPlayInNativePlayer(activeMedia, finalUrl) },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f).height(50.dp)
                ) {
                    Icon(Icons.Rounded.PlayArrow, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Play Now")
                }

                var dlMorphState by remember { mutableStateOf(0) } // 0=idle, 1=probing, 2=done
                LaunchedEffect(dlMorphState) {
                    if (dlMorphState == 1 && activeMedia != null) {
                        kotlinx.coroutines.delay(240L)
                        dlMorphState = 2
                        haptics.confirm()
                        kotlinx.coroutines.delay(260L)
                        onStartDownload(
                            activeMedia,
                            finalUrl,
                            fileName.ifBlank { activeMedia.title },
                            selectedQuality?.label ?: activeMedia.resolutionLabel,
                            selectedFolderId,
                            selectedQuality?.estimatedSizeBytes ?: probedSizeBytes,
                            selectedQuality?.durationMs ?: activeMedia.durationMs,
                            selectedTagIds
                        )
                    }
                }
                val morphCorner by androidx.compose.animation.core.animateDpAsState(
                    targetValue = if (dlMorphState == 0) 14.dp else 25.dp,
                    animationSpec = com.ronnyapps.ronnybrowser.ui.theme.RonnyMotion.impactDp(),
                    label = "dl_btn_corner"
                )
                Box(
                    modifier = Modifier.weight(1.35f).height(50.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Button(
                        enabled = canDownload && dlMorphState == 0,
                        onClick = {
                            if (activeMedia != null && dlMorphState == 0) {
                                haptics.tap()
                                dlMorphState = 1
                            }
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (dlMorphState == 2) androidx.compose.ui.graphics.Color(0xFF10B981) else ext.accentPrimary,
                            contentColor = if (dlMorphState == 2) androidx.compose.ui.graphics.Color.White else ext.onAccentPrimary,
                            disabledContainerColor = if (dlMorphState > 0) {
                                if (dlMorphState == 2) androidx.compose.ui.graphics.Color(0xFF10B981) else ext.accentPrimary
                            } else ext.accentPrimary.copy(alpha = 0.38f),
                            disabledContentColor = if (dlMorphState > 0) {
                                if (dlMorphState == 2) androidx.compose.ui.graphics.Color.White else ext.onAccentPrimary
                            } else ext.onAccentPrimary.copy(alpha = 0.6f)
                        ),
                        shape = RoundedCornerShape(morphCorner),
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = if (dlMorphState == 0) 16.dp else 0.dp),
                        modifier = Modifier
                            .then(
                                if (dlMorphState == 0) Modifier.fillMaxWidth() else Modifier.size(48.dp)
                            )
                            .animateContentSize(com.ronnyapps.ronnybrowser.ui.theme.RonnyMotion.impactIntSize())
                    ) {
                        when (dlMorphState) {
                            1 -> CircularProgressIndicator(
                                color = ext.onAccentPrimary,
                                strokeWidth = 2.4.dp,
                                modifier = Modifier.size(22.dp)
                            )
                            2 -> Icon(
                                Icons.Rounded.CheckCircle,
                                contentDescription = "Queued",
                                modifier = Modifier.size(24.dp)
                            )
                            else -> {
                                Icon(Icons.Rounded.Download, null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Download", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(18.dp))
        }
    }
}
