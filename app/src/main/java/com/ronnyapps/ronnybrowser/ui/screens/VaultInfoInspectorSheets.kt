package com.ronnyapps.ronnybrowser.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ronnyapps.ronnybrowser.core.FormatUtils
import com.ronnyapps.ronnybrowser.core.SmartUrlUtils
import com.ronnyapps.ronnybrowser.data.local.DownloadEntity
import com.ronnyapps.ronnybrowser.data.local.DownloadStatus
import com.ronnyapps.ronnybrowser.ui.components.RollingNumberText
import com.ronnyapps.ronnybrowser.ui.components.RonnyStatusPillController
import com.ronnyapps.ronnybrowser.ui.components.StatusPillTone
import com.ronnyapps.ronnybrowser.ui.icons.RonnyIcons
import com.ronnyapps.ronnybrowser.ui.theme.LocalRonnyColors
import com.ronnyapps.ronnybrowser.ui.theme.LocalRonnyHaptics
import com.ronnyapps.ronnybrowser.ui.theme.ronnyPressScale
import com.ronnyapps.ronnybrowser.ui.theme.ronnySpecularBorder
import java.util.Locale

private fun formatEtaCompact(remainingBytes: Long, speedBytesPerSec: Long): String {
    if (remainingBytes <= 0L || speedBytesPerSec <= 0L) return "--:--"
    val totalSec = (remainingBytes / speedBytesPerSec).coerceAtLeast(1L)
    val hrs = totalSec / 3600L
    val mins = (totalSec % 3600L) / 60L
    val secs = totalSec % 60L
    return when {
        hrs > 0L -> String.format(Locale.US, "%dh %02dm", hrs, mins)
        else -> String.format(Locale.US, "%02dm %02ds", mins, secs)
    }
}

private fun formatTransferredMb(bytes: Long): String {
    val mb = bytes.toDouble() / (1024.0 * 1024.0)
    return if (mb >= 1000.0) String.format(Locale.US, "%.2f GB", mb / 1024.0)
    else String.format(Locale.US, "%.1f MB", mb)
}

/**
 * Live Download Inspector (`i` Sheet) with NumberFlow-style rolling odometer digits:
 * hero percentage (`64.2%`), live speed (`14.8 MB/s`), ETA countdown (`01m 12s`), and transferred MB.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DownloadInspectorSheet(
    item: DownloadEntity,
    activeThreads: Int,
    scrimColor: Color,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onCancel: () -> Unit,
    onOpenSourcePage: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val ext = LocalRonnyColors.current
    val haptics = LocalRonnyHaptics.current
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    val status = item.downloadStatus
    val pctText = String.format(Locale.US, "%.1f%%", (item.progress.coerceIn(0f, 1f) * 100f))
    val speedText = if (status == DownloadStatus.DOWNLOADING && item.speedBytesPerSec > 0L) {
        FormatUtils.formatSpeed(item.speedBytesPerSec)
    } else "0.0 MB/s"
    val etaText = if (status == DownloadStatus.DOWNLOADING && item.totalBytes > item.downloadedBytes) {
        formatEtaCompact(item.totalBytes - item.downloadedBytes, item.speedBytesPerSec)
    } else "--:--"
    val transferredText = formatTransferredMb(item.downloadedBytes)
    val totalLabel = if (item.totalBytes > 0L) FormatUtils.formatBytes(item.totalBytes) else "Unknown"

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        sheetMaxWidth = 480.dp,
        scrimColor = scrimColor,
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
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        "Download Inspector",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        item.title,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (activeThreads > 0 && status == DownloadStatus.DOWNLOADING) {
                    val threadText = if (activeThreads == 1) "1 stream" else "$activeThreads threads"
                    Text(
                        threadText,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = ext.accentPrimary,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(ext.accentPrimary.copy(alpha = 0.16f))
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            Spacer(Modifier.height(16.dp))

            // Hero rolling percentage card
            val heroShape = RoundedCornerShape(18.dp)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(heroShape)
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                    .ronnySpecularBorder(heroShape, width = 0.75.dp, accentGlow = ext.accentPrimary)
                    .padding(18.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                RollingNumberText(
                    text = pctText,
                    fontSize = 38.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = ext.accentPrimary
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    when (status) {
                        DownloadStatus.DOWNLOADING -> if (item.isHls) "Turbo HLS Stream" else "Zero-Copy Multi-Thread"
                        DownloadStatus.MERGING -> "Assembling into Vault"
                        DownloadStatus.PAUSED -> "Paused"
                        DownloadStatus.QUEUED -> "Queued"
                        DownloadStatus.FAILED -> item.errorMessage ?: "Failed"
                        else -> "Completed"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = if (status == DownloadStatus.FAILED) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(14.dp))
                LinearProgressIndicator(
                    progress = { item.progress.coerceIn(0f, 1f) },
                    color = if (status == DownloadStatus.FAILED) MaterialTheme.colorScheme.error else ext.accentPrimary,
                    trackColor = ext.accentPrimary.copy(alpha = 0.16f),
                    modifier = Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(4.dp))
                )
            }

            Spacer(Modifier.height(12.dp))

            // 3-tile rolling telemetry row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                InspectorStatTile(
                    label = "Speed",
                    value = speedText,
                    accent = ext.accentPrimary,
                    modifier = Modifier.weight(1f)
                )
                InspectorStatTile(
                    label = "ETA",
                    value = etaText,
                    accent = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
                InspectorStatTile(
                    label = "Transferred",
                    value = transferredText,
                    subtitle = "/ $totalLabel",
                    accent = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
            }

            // Source / Download link quick actions
            val srcPage = item.effectiveSourcePageUrl
            val dlUrl = item.effectiveDownloadUrl
            if (!srcPage.isNullOrBlank() || !dlUrl.isNullOrBlank()) {
                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (!srcPage.isNullOrBlank()) {
                        OutlinedButton(
                            onClick = {
                                haptics.tap()
                                onDismiss()
                                onOpenSourcePage(srcPage)
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(RonnyIcons.Share, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Source Page", fontSize = 12.sp, maxLines = 1)
                        }
                    }
                    if (!dlUrl.isNullOrBlank()) {
                        OutlinedButton(
                            onClick = {
                                haptics.confirm()
                                copyToClipboard(context, "Download URL", dlUrl)
                                RonnyStatusPillController.show("Download link copied", RonnyIcons.Copy, StatusPillTone.ACCENT)
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(RonnyIcons.Copy, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Copy Link", fontSize = 12.sp, maxLines = 1)
                        }
                    }
                }
            }

            Spacer(Modifier.height(14.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        haptics.tap()
                        onCancel()
                        onDismiss()
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f).height(48.dp)
                ) {
                    Icon(RonnyIcons.Trash, null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(17.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Cancel", color = MaterialTheme.colorScheme.error)
                }
                Button(
                    onClick = {
                        haptics.tap()
                        if (status == DownloadStatus.DOWNLOADING || status == DownloadStatus.QUEUED) onPause()
                        else onResume()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ext.accentPrimary,
                        contentColor = ext.onAccentPrimary
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1.3f).height(48.dp)
                ) {
                    Icon(
                        if (status == DownloadStatus.DOWNLOADING || status == DownloadStatus.QUEUED) RonnyIcons.Pause else RonnyIcons.Play,
                        null,
                        modifier = Modifier.size(17.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        if (status == DownloadStatus.DOWNLOADING || status == DownloadStatus.QUEUED) "Pause" else "Resume",
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            Spacer(Modifier.height(18.dp))
        }
    }
}

@Composable
private fun InspectorStatTile(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier,
    subtitle: String? = null
) {
    val shape = RoundedCornerShape(14.dp)
    Column(
        modifier = modifier
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .ronnySpecularBorder(shape, width = 0.75.dp)
            .padding(horizontal = 10.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1
        )
        Spacer(Modifier.height(4.dp))
        RollingNumberText(
            text = value,
            fontSize = 13.5.sp,
            fontWeight = FontWeight.Bold,
            color = accent
        )
        if (!subtitle.isNullOrBlank()) {
            Text(
                subtitle,
                fontSize = 10.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
    }
}

/**
 * File Details / Info Sheet for completed Vault items showing clickable Source Page domain,
 * Download Link, file fingerprint (SHA-256), and link preservation status.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VaultFileInfoSheet(
    item: DownloadEntity,
    folderName: String,
    scrimColor: Color,
    onOpenSourcePage: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val ext = LocalRonnyColors.current
    val haptics = LocalRonnyHaptics.current
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    val srcPage = item.effectiveSourcePageUrl
    val dlUrl = item.effectiveDownloadUrl
    val hasLinks = !srcPage.isNullOrBlank() || !dlUrl.isNullOrBlank()
    val cardShape = RoundedCornerShape(14.dp)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        sheetMaxWidth = 480.dp,
        scrimColor = scrimColor,
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
        contentColor = MaterialTheme.colorScheme.onSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                "File Details",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                item.title,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            // File metadata grid
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(cardShape)
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                    .ronnySpecularBorder(cardShape, width = 0.75.dp)
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                InfoMetaRow("File Name", item.fileName)
                InfoMetaRow("Format & Size", "${item.extension.uppercase()} • ${FormatUtils.formatBytes(item.totalBytes)}")
                if (item.durationMs > 0L) {
                    InfoMetaRow("Duration", FormatUtils.formatDuration(item.durationMs))
                }
                InfoMetaRow("Vault Folder", folderName)
                if (!item.fileSha256.isNullOrBlank()) {
                    InfoMetaRow("SHA-256", "${item.fileSha256.take(12)}…${item.fileSha256.takeLast(6)}")
                }
                InfoMetaRow(
                    "Link Survival",
                    when {
                        !hasLinks -> "No links attached"
                        item.extension.lowercase() in setOf("mp4", "m4v", "m4a") -> "Embedded MP4 + Ledger"
                        else -> "SHA-256 Ledger"
                    }
                )
            }

            if (!srcPage.isNullOrBlank()) {
                val host = SmartUrlUtils.extractDisplayUrl(srcPage)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .ronnyPressScale(0.97f)
                        .clip(cardShape)
                        .background(ext.accentPrimary.copy(alpha = 0.12f))
                        .ronnySpecularBorder(cardShape, width = 0.75.dp, accentGlow = ext.accentPrimary)
                        .clickable {
                            haptics.tap()
                            onDismiss()
                            onOpenSourcePage(srcPage)
                        }
                        .padding(start = 14.dp, end = 6.dp, top = 10.dp, bottom = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Source Page (Tap to Open)", style = MaterialTheme.typography.labelSmall, color = ext.accentPrimary, fontWeight = FontWeight.Bold)
                        Text(host.ifBlank { srcPage }, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(srcPage, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    IconButton(onClick = {
                        haptics.confirm()
                        copyToClipboard(context, "Source Page URL", srcPage)
                        RonnyStatusPillController.show("Source page link copied", RonnyIcons.Copy, StatusPillTone.ACCENT)
                    }) {
                        Icon(RonnyIcons.Copy, "Copy Source Link", tint = ext.accentPrimary, modifier = Modifier.size(18.dp))
                    }
                }
            }

            if (!dlUrl.isNullOrBlank()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .ronnyPressScale(0.97f)
                        .clip(cardShape)
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                        .ronnySpecularBorder(cardShape, width = 0.75.dp)
                        .clickable {
                            haptics.confirm()
                            copyToClipboard(context, "Download URL", dlUrl)
                            RonnyStatusPillController.show("Download link copied", RonnyIcons.Copy, StatusPillTone.ACCENT)
                        }
                        .padding(start = 14.dp, end = 6.dp, top = 10.dp, bottom = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Download Link (Tap to Copy)", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, fontWeight = FontWeight.Bold)
                        Text(dlUrl, style = MaterialTheme.typography.bodySmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    }
                    IconButton(onClick = {
                        haptics.confirm()
                        copyToClipboard(context, "Download URL", dlUrl)
                        RonnyStatusPillController.show("Download link copied", RonnyIcons.Copy, StatusPillTone.ACCENT)
                    }) {
                        Icon(RonnyIcons.Copy, "Copy Download Link", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                    }
                }
            }

            Spacer(Modifier.height(10.dp))
        }
    }
}

@Composable
private fun InfoMetaRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.width(12.dp))
        Text(
            value,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

fun copyToClipboard(context: Context, label: String, text: String) {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    cm.setPrimaryClip(ClipData.newPlainText(label, text))
}
