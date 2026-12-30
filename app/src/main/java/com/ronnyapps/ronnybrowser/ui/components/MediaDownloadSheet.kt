package com.ronnyapps.ronnybrowser.ui.components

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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ronnyapps.ronnybrowser.core.FormatUtils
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
        durationMs: Long
    ) -> Unit
) {
    val ext = LocalRonnyColors.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var selectedMedia by remember(detectedMedia) {
        mutableStateOf(detectedMedia.firstOrNull { !it.isDrmProtected } ?: detectedMedia.firstOrNull())
    }
    var fileName by remember(selectedMedia?.id) {
        mutableStateOf(selectedMedia?.title ?: "Video")
    }
    var selectedFolderId by remember { mutableStateOf<Long?>(vaultFolders.firstOrNull()?.id) }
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
        containerColor = ext.surfaceElevated,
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
                        "Detected Media (${detectedMedia.size})",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        "Saves strictly to your Private In-App Vault",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Icon(
                    Icons.Rounded.Lock,
                    contentDescription = null,
                    tint = ext.accentPrimary,
                    modifier = Modifier.size(22.dp)
                )
            }

            Spacer(Modifier.height(14.dp))

            if (detectedMedia.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(ext.surfacePill)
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

            // Stream selector list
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
                            .background(if (isSelected) ext.accentPrimary.copy(alpha = 0.14f) else ext.surfacePill)
                            .border(
                                width = if (isSelected) 1.5.dp else 1.dp,
                                color = if (isSelected) ext.accentPrimary else ext.borderSubtle,
                                shape = RoundedCornerShape(14.dp)
                            )
                            .clickable { selectedMedia = item }
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(ext.accentPrimary.copy(alpha = 0.18f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                if (item.isAudio) Icons.Rounded.Audiotrack else Icons.Rounded.Videocam,
                                contentDescription = null,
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
                                        .background(ext.accentPrimary.copy(alpha = 0.15f))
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
                            Icon(
                                Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = ext.accentPrimary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }

            // Quality selector (HLS)
            if (loadingMeta) {
                Row(
                    modifier = Modifier.padding(vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = ext.accentPrimary)
                    Text("Inspecting stream qualities & size...", style = MaterialTheme.typography.bodyMedium)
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
                    Icon(Icons.Rounded.Shield, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                    Text(metaError!!, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error)
                }
            } else if (hlsQualities.isNotEmpty()) {
                Spacer(Modifier.height(10.dp))
                Text("Select Quality", style = MaterialTheme.typography.labelLarge)
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    hlsQualities.forEach { q ->
                        val sizeStr = if (q.estimatedSizeBytes > 0L) " • ~${FormatUtils.formatBytes(q.estimatedSizeBytes)}" else ""
                        FilterChip(
                            selected = selectedQuality?.id == q.id,
                            onClick = { selectedQuality = q },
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

            // Editable filename
            OutlinedTextField(
                value = fileName,
                onValueChange = { fileName = it },
                label = { Text("File name") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(Modifier.height(12.dp))

            // Vault Folder picker
            Text("Vault Folder", style = MaterialTheme.typography.labelLarge)
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                vaultFolders.forEach { folder ->
                    FilterChip(
                        selected = selectedFolderId == folder.id,
                        onClick = { selectedFolderId = folder.id },
                        leadingIcon = {
                            Icon(Icons.Rounded.Folder, contentDescription = null, modifier = Modifier.size(16.dp))
                        },
                        label = { Text(folder.name) }
                    )
                }
                FilterChip(
                    selected = selectedFolderId == null,
                    onClick = { selectedFolderId = null },
                    label = { Text("Unfiled Vault") }
                )
                // Mandatory safety toggle: Public Downloads hidden unless explicitly enabled in Settings!
                if (showPublicDownloadsOption) {
                    FilterChip(
                        selected = false,
                        enabled = false,
                        onClick = {},
                        leadingIcon = {
                            Icon(Icons.Rounded.Public, contentDescription = null, modifier = Modifier.size(16.dp))
                        },
                        label = { Text("Public Export via Vault") }
                    )
                }
            }

            Spacer(Modifier.height(16.dp))

            // Actions
            val activeMedia = selectedMedia
            val finalUrl = selectedQuality?.streamUrl ?: activeMedia?.url.orEmpty()
            val canDownload = activeMedia != null && !activeMedia.isDrmProtected &&
                selectedQuality?.isDrmProtected != true && activeMedia.kind != MediaKind.DASH

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        if (activeMedia != null) {
                            onPlayInNativePlayer(activeMedia, finalUrl)
                        }
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                ) {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Play Now")
                }

                Button(
                    enabled = canDownload,
                    onClick = {
                        if (activeMedia != null) {
                            onStartDownload(
                                activeMedia,
                                finalUrl,
                                fileName.ifBlank { activeMedia.title },
                                selectedQuality?.label ?: activeMedia.resolutionLabel,
                                selectedFolderId,
                                selectedQuality?.estimatedSizeBytes ?: probedSizeBytes,
                                selectedQuality?.durationMs ?: activeMedia.durationMs
                            )
                        }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ext.accentPrimary,
                        contentColor = Color(0xFF050A14)
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1.35f)
                        .height(50.dp)
                ) {
                    Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Download", fontWeight = FontWeight.Bold)
                }
            }

            Spacer(Modifier.height(18.dp))
        }
    }
}
