package com.ronnyapps.ronnybrowser.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import com.ronnyapps.ronnybrowser.data.repository.VaultGridMode
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.DriveFileMove
import androidx.compose.material.icons.automirrored.rounded.Label
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckBox
import androidx.compose.material.icons.rounded.CheckBoxOutlineBlank
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RangeSlider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ronnyapps.ronnybrowser.data.local.DownloadWithTags
import com.ronnyapps.ronnybrowser.data.local.TagDao
import com.ronnyapps.ronnybrowser.data.local.TagEntity
import com.ronnyapps.ronnybrowser.data.local.VaultFolderEntity
import com.ronnyapps.ronnybrowser.ui.theme.LocalRonnyColors
import com.ronnyapps.ronnybrowser.ui.theme.LocalRonnyHaptics
import com.ronnyapps.ronnybrowser.ui.theme.RonnyMotion
import com.ronnyapps.ronnybrowser.ui.theme.ronnyPressScale
import com.ronnyapps.ronnybrowser.ui.theme.ronnySpecularBorder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.ceil
import kotlin.math.pow
import kotlin.math.roundToLong

const val VAULT_BYTES_PER_MB = 1024L * 1024L
const val UNFILED_SCOPE_FOLDER_ID = -2L

val VAULT_TAG_COLOR_PALETTE: List<String?> = listOf(
    null,       // Active Theme Accent
    "#3B82F6",  // Blue
    "#10B981",  // Emerald
    "#22D3EE",  // Cyan
    "#A855F7",  // Violet
    "#F43F5E",  // Coral
    "#F59E0B",  // Amber
    "#EC4899"   // Rose
)

fun parseTagColor(colorHex: String?, fallback: Color): Color {
    if (colorHex.isNullOrBlank()) return fallback
    return runCatching { Color(android.graphics.Color.parseColor(colorHex)) }.getOrDefault(fallback)
}

enum class TagMatchMode(val label: String) {
    ANY("ANY"),
    ALL("ALL")
}

enum class FolderScopeMode(val label: String) {
    ALL_FOLDERS("All Folders"),
    CURRENT_FOLDER("Current Folder"),
    SPECIFIC_FOLDERS("Specific Folders")
}

enum class VaultFileType(val label: String) {
    ALL("All"),
    VIDEO("Video"),
    AUDIO("Audio")
}

enum class SizeBracket(val label: String, val minBytes: Long, val maxBytes: Long?) {
    ANY("Any", 0L, null),
    UNDER_10("< 10 MB", 0L, 10L * VAULT_BYTES_PER_MB),
    BETWEEN_10_100("10–100 MB", 10L * VAULT_BYTES_PER_MB, 100L * VAULT_BYTES_PER_MB),
    BETWEEN_100_500("100–500 MB", 100L * VAULT_BYTES_PER_MB, 500L * VAULT_BYTES_PER_MB),
    OVER_500("500 MB+", 500L * VAULT_BYTES_PER_MB, null)
}

data class SizeFilterRange(
    val minBytes: Long = 0L,
    val maxBytes: Long? = null,
    val bracket: SizeBracket = SizeBracket.ANY
) {
    val isActive: Boolean get() = minBytes > 0L || maxBytes != null

    fun matches(fileBytes: Long): Boolean {
        if (fileBytes < minBytes) return false
        if (maxBytes != null && fileBytes > maxBytes) return false
        return true
    }
}

enum class TriTagState {
    OFF,
    INDETERMINATE,
    ON
}

fun computeMaxSliderMb(items: List<DownloadWithTags>): Float {
    val maxBytes = items.maxOfOrNull { it.download.totalBytes } ?: 0L
    val rawMb = (maxBytes.toDouble() / VAULT_BYTES_PER_MB.toDouble()).toFloat()
    return when {
        rawMb <= 50f -> 50f
        rawMb <= 100f -> ceil(rawMb / 10f) * 10f
        rawMb <= 500f -> ceil(rawMb / 50f) * 50f
        rawMb <= 1000f -> ceil(rawMb / 100f) * 100f
        else -> ceil(rawMb / 250f) * 250f
    }.coerceAtLeast(50f)
}

private const val SLIDER_CURVE_EXP = 2.2f

fun sliderFractionToMb(fraction: Float, maxMb: Float): Long {
    val clamped = fraction.coerceIn(0f, 1f)
    if (clamped <= 0.002f) return 0L
    if (clamped >= 0.998f) return maxMb.roundToLong()
    return (maxMb * clamped.pow(SLIDER_CURVE_EXP)).roundToLong().coerceIn(0L, maxMb.roundToLong())
}

fun mbToSliderFraction(mb: Long, maxMb: Float): Float {
    if (maxMb <= 0f || mb <= 0L) return 0f
    if (mb >= maxMb.roundToLong()) return 1f
    return (mb.toFloat() / maxMb).coerceIn(0f, 1f).pow(1f / SLIDER_CURVE_EXP)
}

fun formatSizeRangeReadout(range: SizeFilterRange, maxSliderMb: Float): String {
    if (!range.isActive) return "Any size"
    val minMb = range.minBytes / VAULT_BYTES_PER_MB
    val maxMb = range.maxBytes?.let { it / VAULT_BYTES_PER_MB }
    return when {
        range.bracket == SizeBracket.UNDER_10 -> "< 10 MB"
        range.bracket == SizeBracket.OVER_500 -> "500 MB+"
        range.bracket != SizeBracket.ANY -> range.bracket.label
        minMb <= 0L && maxMb != null -> "0 MB – $maxMb MB"
        minMb > 0L && maxMb == null -> "$minMb MB – ${maxSliderMb.roundToLong()} MB+"
        maxMb != null -> "$minMb MB – $maxMb MB"
        else -> "Any size"
    }
}

@Composable
fun VaultTagPill(
    tag: TagEntity,
    fallbackAccent: Color,
    modifier: Modifier = Modifier
) {
    val color = parseTagColor(tag.colorHex, fallbackAccent)
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .background(color.copy(alpha = 0.16f))
            .border(0.8.dp, color.copy(alpha = 0.4f), RoundedCornerShape(6.dp))
            .padding(horizontal = 5.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Box(
            modifier = Modifier
                .size(5.dp)
                .clip(CircleShape)
                .background(color)
        )
        Text(
            text = tag.name,
            fontSize = 9.5.sp,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun VaultFloatingBulkActionBar(
    selectedCount: Int,
    accent: Color,
    onTag: () -> Unit,
    onMove: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = LocalRonnyColors.current
    val haptics = LocalRonnyHaptics.current

    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 14.dp),
        contentAlignment = Alignment.Center
    ) {
        val barShape = RoundedCornerShape(24.dp)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 460.dp)
                .clip(barShape)
                .background(MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.96f))
                .ronnySpecularBorder(barShape, width = 0.75.dp)
                .padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            BulkDockButton(
                icon = com.ronnyapps.ronnybrowser.ui.icons.RonnyIcons.Tag,
                label = "Tag ($selectedCount)",
                tint = accent,
                modifier = Modifier.weight(1f),
                onClick = { haptics.tap(); onTag() }
            )
            BulkDockButton(
                icon = com.ronnyapps.ronnybrowser.ui.icons.RonnyIcons.Folder,
                label = "Move",
                tint = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f),
                onClick = { haptics.tap(); onMove() }
            )
            BulkDockButton(
                icon = com.ronnyapps.ronnybrowser.ui.icons.RonnyIcons.Trash,
                label = "Delete",
                tint = MaterialTheme.colorScheme.error,
                modifier = Modifier.weight(1f),
                onClick = { haptics.tap(); onDelete() }
            )
        }
    }
}

@Composable
private fun BulkDockButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    tint: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Column(
        modifier = modifier
            .ronnyPressScale(0.92f)
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp, horizontal = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(22.dp))
        Text(
            label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = tint,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AssignTagsSheet(
    targetItems: List<DownloadWithTags>,
    allTags: List<TagEntity>,
    tagDao: TagDao,
    scrimColor: Color,
    initialManageMode: Boolean = false,
    onDismiss: () -> Unit,
    onApplied: () -> Unit
) {
    val ext = LocalRonnyColors.current
    val haptics = LocalRonnyHaptics.current
    val scope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    val isBulk = targetItems.size > 1
    var manageMode by remember { mutableStateOf(initialManageMode || targetItems.isEmpty()) }
    var newTagName by remember { mutableStateOf("") }
    var newTagColorHex by remember { mutableStateOf<String?>(null) }
    var tagError by remember { mutableStateOf<String?>(null) }

    // Initial tri-state computed from target items
    val initialStates = remember(targetItems, allTags) {
        val map = mutableMapOf<Long, TriTagState>()
        if (targetItems.isNotEmpty()) {
            allTags.forEach { tag ->
                val countWith = targetItems.count { item -> item.tags.any { it.id == tag.id } }
                map[tag.id] = when {
                    countWith == 0 -> TriTagState.OFF
                    countWith == targetItems.size -> TriTagState.ON
                    else -> TriTagState.INDETERMINATE
                }
            }
        }
        map
    }
    val tagStates = remember(targetItems) {
        mutableStateMapOf<Long, TriTagState>().apply { putAll(initialStates) }
    }

    var tagToRename by remember { mutableStateOf<TagEntity?>(null) }
    var tagToDelete by remember { mutableStateOf<TagEntity?>(null) }

    fun submitNewTag() {
        val clean = newTagName.trim()
        if (clean.isEmpty()) {
            tagError = "Enter a tag name"
            return
        }
        scope.launch {
            val created = withContext(Dispatchers.IO) {
                tagDao.createOrGetTag(clean, newTagColorHex)
            }
            if (targetItems.isNotEmpty()) {
                tagStates[created.id] = TriTagState.ON
            }
            newTagName = ""
            tagError = null
            haptics.confirm()
        }
    }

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
            AnimatedContent(
                targetState = manageMode,
                transitionSpec = {
                    val dir = if (targetState) 1 else -1
                    (slideInHorizontally(RonnyMotion.impactIntOffset()) { it / 4 * dir } +
                        fadeIn(RonnyMotion.ScreenFade)) togetherWith
                        (slideOutHorizontally(RonnyMotion.impactIntOffset()) { -it / 4 * dir } +
                            fadeOut(RonnyMotion.ScreenFade))
                },
                label = "tag_sheet_mode"
            ) { isManaging ->
                if (!isManaging) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    if (isBulk) "Tag ${targetItems.size} Files" else "Assign Tags",
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    if (isBulk) "Tap chips to add, keep mixed, or remove across all selected"
                                    else targetItems.firstOrNull()?.download?.title.orEmpty(),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            TextButton(onClick = { haptics.tap(); manageMode = true }) {
                                Icon(Icons.Rounded.Settings, null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Manage", fontWeight = FontWeight.SemiBold)
                            }
                        }

                        Spacer(Modifier.height(12.dp))

                        // Inline "+ New Tag" input + subtle color dot picker
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = newTagName,
                                onValueChange = { newTagName = it; tagError = null },
                                placeholder = { Text("New tag (e.g., Understand)") },
                                singleLine = true,
                                isError = tagError != null,
                                shape = RoundedCornerShape(14.dp),
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                                keyboardActions = KeyboardActions(onDone = { submitNewTag() }),
                                modifier = Modifier.weight(1f)
                            )
                            Button(
                                onClick = { submitNewTag() },
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = ext.accentPrimary,
                                    contentColor = ext.onAccentPrimary
                                ),
                                modifier = Modifier.height(52.dp)
                            ) {
                                Icon(Icons.Rounded.Add, "Add tag", modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(2.dp))
                                Text("Add", fontWeight = FontWeight.Bold)
                            }
                        }
                        if (tagError != null) {
                            Text(
                                tagError!!,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.error,
                                modifier = Modifier.padding(start = 6.dp, top = 4.dp)
                            )
                        }

                        Spacer(Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "Color",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            VAULT_TAG_COLOR_PALETTE.forEach { hex ->
                                val c = parseTagColor(hex, ext.accentPrimary)
                                val selected = newTagColorHex == hex
                                Box(
                                    modifier = Modifier
                                        .size(22.dp)
                                        .ronnyPressScale(0.88f)
                                        .clip(CircleShape)
                                        .background(c)
                                        .border(
                                            width = if (selected) 2.dp else 1.dp,
                                            color = if (selected) MaterialTheme.colorScheme.onBackground else ext.borderSubtle,
                                            shape = CircleShape
                                        )
                                        .clickable {
                                            haptics.tick()
                                            newTagColorHex = hex
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (selected) {
                                        Box(
                                            modifier = Modifier
                                                .size(6.dp)
                                                .clip(CircleShape)
                                                .background(MaterialTheme.colorScheme.background)
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(Modifier.height(14.dp))

                        if (allTags.isEmpty()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                                    .padding(18.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    "No custom tags yet. Type a name above to create your first tag.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        } else {
                            FlowRow(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(max = 240.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                allTags.forEach { tag ->
                                    val state = tagStates[tag.id] ?: initialStates[tag.id] ?: TriTagState.OFF
                                    val tagColor = parseTagColor(tag.colorHex, ext.accentPrimary)
                                    val selectedBg = when (state) {
                                        TriTagState.ON -> tagColor.copy(alpha = 0.22f)
                                        TriTagState.INDETERMINATE -> tagColor.copy(alpha = 0.12f)
                                        TriTagState.OFF -> MaterialTheme.colorScheme.surfaceContainerHigh
                                    }
                                    val borderColor = when (state) {
                                        TriTagState.ON -> tagColor
                                        TriTagState.INDETERMINATE -> tagColor.copy(alpha = 0.65f)
                                        TriTagState.OFF -> ext.borderSubtle
                                    }
                                    Row(
                                        modifier = Modifier
                                            .ronnyPressScale(0.94f)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(selectedBg)
                                            .border(
                                                width = if (state == TriTagState.OFF) 1.dp else 1.5.dp,
                                                color = borderColor,
                                                shape = RoundedCornerShape(12.dp)
                                            )
                                            .clickable {
                                                haptics.tick()
                                                tagStates[tag.id] = when (state) {
                                                    TriTagState.INDETERMINATE -> TriTagState.ON
                                                    TriTagState.ON -> TriTagState.OFF
                                                    TriTagState.OFF -> TriTagState.ON
                                                }
                                            }
                                            .padding(horizontal = 12.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        when (state) {
                                            TriTagState.ON -> Icon(
                                                Icons.Rounded.Check,
                                                null,
                                                tint = tagColor,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            TriTagState.INDETERMINATE -> Icon(
                                                Icons.Rounded.Remove,
                                                null,
                                                tint = tagColor,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            TriTagState.OFF -> Box(
                                                modifier = Modifier
                                                    .size(8.dp)
                                                    .clip(CircleShape)
                                                    .background(tagColor)
                                            )
                                        }
                                        Text(
                                            tag.name,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = if (state == TriTagState.OFF) FontWeight.Medium else FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }
                            if (isBulk && allTags.any { (tagStates[it.id] ?: initialStates[it.id]) == TriTagState.INDETERMINATE }) {
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    "– Dash = assigned to some selected files (kept unchanged)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Spacer(Modifier.height(18.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = onDismiss,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.weight(1f).height(48.dp)
                            ) { Text("Cancel") }

                            Button(
                                onClick = {
                                    val addIds = mutableSetOf<Long>()
                                    val removeIds = mutableSetOf<Long>()
                                    allTags.forEach { tag ->
                                        val finalState = tagStates[tag.id] ?: initialStates[tag.id] ?: TriTagState.OFF
                                        when (finalState) {
                                            TriTagState.ON -> addIds.add(tag.id)
                                            TriTagState.OFF -> removeIds.add(tag.id)
                                            TriTagState.INDETERMINATE -> { /* leave unchanged */ }
                                        }
                                    }
                                    // Also include any tag created right inside this sheet
                                    tagStates.forEach { (id, state) ->
                                        if (state == TriTagState.ON) addIds.add(id)
                                        else if (state == TriTagState.OFF) removeIds.add(id)
                                    }
                                    val targetIds = targetItems.map { it.download.id }
                                    scope.launch(Dispatchers.IO) {
                                        tagDao.applyBulkTagChanges(targetIds, addIds, removeIds)
                                    }
                                    haptics.confirm()
                                    onApplied()
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = ext.accentPrimary,
                                    contentColor = ext.onAccentPrimary
                                ),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.weight(1.4f).height(48.dp)
                            ) {
                                Text("Apply", fontWeight = FontWeight.Bold)
                            }
                        }
                        Spacer(Modifier.height(18.dp))
                    }
                } else {
                    // Manage Tags panel
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (targetItems.isNotEmpty()) {
                                IconButton(onClick = { haptics.tap(); manageMode = false }) {
                                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back to assign")
                                }
                            }
                            Text(
                                "Manage Tags (${allTags.size})",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(onClick = onDismiss) {
                                Icon(Icons.Rounded.Close, "Close")
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        // Inline create in manage mode as well
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = newTagName,
                                onValueChange = { newTagName = it; tagError = null },
                                placeholder = { Text("Create new tag...") },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                                keyboardActions = KeyboardActions(onDone = { submitNewTag() }),
                                modifier = Modifier.weight(1f)
                            )
                            Button(
                                onClick = { submitNewTag() },
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = ext.accentPrimary,
                                    contentColor = ext.onAccentPrimary
                                ),
                                modifier = Modifier.height(52.dp)
                            ) {
                                Icon(Icons.Rounded.Add, "Add")
                            }
                        }
                        Spacer(Modifier.height(12.dp))
                        if (allTags.isEmpty()) {
                            Text(
                                "No tags created yet.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(vertical = 24.dp)
                            )
                        } else {
                            LazyColumn(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(max = 320.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                items(allTags, key = { it.id }) { tag ->
                                    val c = parseTagColor(tag.colorHex, ext.accentPrimary)
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                                            .padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(12.dp)
                                                .clip(CircleShape)
                                                .background(c)
                                        )
                                        Spacer(Modifier.width(10.dp))
                                        Text(
                                            tag.name,
                                            style = MaterialTheme.typography.bodyLarge,
                                            fontWeight = FontWeight.Medium,
                                            modifier = Modifier.weight(1f),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        IconButton(onClick = { haptics.tap(); tagToRename = tag }) {
                                            Icon(Icons.Rounded.Edit, "Rename tag", modifier = Modifier.size(18.dp))
                                        }
                                        IconButton(onClick = { haptics.tap(); tagToDelete = tag }) {
                                            Icon(
                                                Icons.Rounded.Delete,
                                                "Delete tag",
                                                tint = MaterialTheme.colorScheme.error,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                        Spacer(Modifier.height(18.dp))
                    }
                }
            }
        }
    }

    tagToRename?.let { target ->
        var text by remember(target.id) { mutableStateOf(target.name) }
        var colorHex by remember(target.id) { mutableStateOf(target.colorHex) }
        var error by remember { mutableStateOf<String?>(null) }

        AlertDialog(
            onDismissRequest = { tagToRename = null },
            title = { Text("Edit Tag") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = text,
                        onValueChange = { text = it; error = null },
                        singleLine = true,
                        isError = error != null,
                        supportingText = error?.let { msg -> { Text(msg) } },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        VAULT_TAG_COLOR_PALETTE.forEach { hex ->
                            val c = parseTagColor(hex, ext.accentPrimary)
                            val sel = colorHex == hex
                            Box(
                                modifier = Modifier
                                    .size(24.dp)
                                    .clip(CircleShape)
                                    .background(c)
                                    .border(
                                        width = if (sel) 2.5.dp else 1.dp,
                                        color = if (sel) MaterialTheme.colorScheme.onBackground else ext.borderSubtle,
                                        shape = CircleShape
                                    )
                                    .clickable { haptics.tick(); colorHex = hex }
                            )
                        }
                    }
                }
            },
            dismissButton = { TextButton(onClick = { tagToRename = null }) { Text("Cancel") } },
            confirmButton = {
                TextButton(onClick = {
                    val clean = text.trim()
                    if (clean.isEmpty()) {
                        error = "Tag name cannot be empty"
                        return@TextButton
                    }
                    scope.launch {
                        val duplicate = withContext(Dispatchers.IO) {
                            tagDao.getByNameInsensitive(clean)
                        }
                        if (duplicate != null && duplicate.id != target.id) {
                            error = "A tag named \"$clean\" already exists"
                            return@launch
                        }
                        withContext(Dispatchers.IO) {
                            tagDao.updateTag(target.copy(name = clean, colorHex = colorHex))
                        }
                        haptics.confirm()
                        tagToRename = null
                    }
                }) { Text("Save", fontWeight = FontWeight.Bold) }
            }
        )
    }

    tagToDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { tagToDelete = null },
            title = { Text("Delete tag \"${target.name}\"?") },
            text = { Text("Your downloaded files stay completely safe — only this tag label will be removed.") },
            dismissButton = { TextButton(onClick = { tagToDelete = null }) { Text("Cancel") } },
            confirmButton = {
                TextButton(onClick = {
                    scope.launch(Dispatchers.IO) { tagDao.deleteTag(target) }
                    haptics.confirm()
                    tagToDelete = null
                }) { Text("Delete", color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold) }
            }
        )
    }
}

@Composable
fun VaultInlineSizeFilterPanel(
    sizeRange: SizeFilterRange,
    maxSliderMb: Float,
    accent: Color,
    onChangeRange: (SizeFilterRange) -> Unit
) {
    val ext = LocalRonnyColors.current
    val haptics = LocalRonnyHaptics.current

    val startFraction = remember(sizeRange.minBytes, maxSliderMb) {
        mbToSliderFraction(sizeRange.minBytes / VAULT_BYTES_PER_MB, maxSliderMb)
    }
    val endFraction = remember(sizeRange.maxBytes, maxSliderMb) {
        sizeRange.maxBytes?.let { mbToSliderFraction(it / VAULT_BYTES_PER_MB, maxSliderMb) } ?: 1f
    }
    var lastTickBucket by remember { mutableLongStateOf(-1L) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .ronnySpecularBorder(RoundedCornerShape(16.dp), width = 0.75.dp)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "File Size",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = formatSizeRangeReadout(sizeRange, maxSliderMb),
                style = MaterialTheme.typography.labelMedium.merge(
                    TextStyle(fontFeatureSettings = "tnum")
                ),
                fontWeight = FontWeight.Bold,
                color = if (sizeRange.isActive) accent else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            SizeBracket.entries.forEach { bracket ->
                val selected = sizeRange.bracket == bracket &&
                    sizeRange.minBytes == bracket.minBytes &&
                    sizeRange.maxBytes == bracket.maxBytes
                FilterChip(
                    selected = selected,
                    onClick = {
                        haptics.tick()
                        onChangeRange(
                            SizeFilterRange(
                                minBytes = bracket.minBytes,
                                maxBytes = bracket.maxBytes,
                                bracket = bracket
                            )
                        )
                    },
                    label = { Text(bracket.label, fontSize = 11.5.sp) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = accent.copy(alpha = 0.2f),
                        selectedLabelColor = accent
                    )
                )
            }
        }

        RangeSlider(
            value = startFraction..endFraction,
            onValueChange = { range ->
                val minMb = sliderFractionToMb(range.start, maxSliderMb)
                val maxMb = sliderFractionToMb(range.endInclusive, maxSliderMb)
                val bucket = minMb * 100_000L + maxMb
                if (bucket != lastTickBucket && (minMb % 10L == 0L || maxMb % 10L == 0L)) {
                    lastTickBucket = bucket
                    haptics.tick()
                }
                val resolvedMaxBytes = if (range.endInclusive >= 0.995f) null else maxMb * VAULT_BYTES_PER_MB
                val bracket = if (minMb == 0L && resolvedMaxBytes == null) SizeBracket.ANY else SizeBracket.ANY
                onChangeRange(
                    SizeFilterRange(
                        minBytes = minMb * VAULT_BYTES_PER_MB,
                        maxBytes = resolvedMaxBytes,
                        bracket = if (minMb == 0L && resolvedMaxBytes == null) SizeBracket.ANY else bracket
                    )
                )
            },
            onValueChangeFinished = { haptics.tick() },
            valueRange = 0f..1f,
            colors = SliderDefaults.colors(
                thumbColor = accent,
                activeTrackColor = accent,
                inactiveTrackColor = accent.copy(alpha = 0.18f)
            )
        )
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(
                "0 MB",
                style = MaterialTheme.typography.labelSmall.merge(TextStyle(fontFeatureSettings = "tnum")),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                "${maxSliderMb.roundToLong()} MB",
                style = MaterialTheme.typography.labelSmall.merge(TextStyle(fontFeatureSettings = "tnum")),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VaultCompoundFilterSheet(
    folders: List<VaultFolderEntity>,
    folderScopeMode: FolderScopeMode,
    specificFolderIds: Set<Long>,
    fileType: VaultFileType,
    sizeRange: SizeFilterRange,
    maxSliderMb: Float,
    matchingCount: Int,
    scrimColor: Color,
    sortLabels: List<String> = listOf("Newest", "Name", "Size"),
    selectedSortIndex: Int = 0,
    onSelectSortIndex: (Int) -> Unit = {},
    vaultGridMode: VaultGridMode = VaultGridMode.AUTO,
    onChangeVaultGridMode: (VaultGridMode) -> Unit = {},
    onChangeFolderScope: (FolderScopeMode, Set<Long>) -> Unit,
    onChangeFileType: (VaultFileType) -> Unit,
    onChangeSizeRange: (SizeFilterRange) -> Unit,
    onResetAll: () -> Unit,
    onDismiss: () -> Unit
) {
    val ext = LocalRonnyColors.current
    val haptics = LocalRonnyHaptics.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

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
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .navigationBarsPadding()
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "Download & Vault Settings",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                TextButton(onClick = { haptics.tick(); onResetAll() }) {
                    Text("Reset", color = ext.accentPrimary, fontWeight = FontWeight.SemiBold)
                }
            }

            Spacer(Modifier.height(10.dp))
            Text(
                "Sort Order",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                sortLabels.forEachIndexed { idx, label ->
                    FilterChip(
                        selected = selectedSortIndex == idx,
                        onClick = { haptics.tick(); onSelectSortIndex(idx) },
                        label = { Text(label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = ext.accentPrimary.copy(alpha = 0.2f),
                            selectedLabelColor = ext.accentPrimary
                        )
                    )
                }
            }

            Spacer(Modifier.height(12.dp))
            HorizontalDivider(color = ext.borderSubtle)
            Spacer(Modifier.height(12.dp))

            Text(
                "Grid Layout",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                VaultGridMode.entries.forEach { mode ->
                    FilterChip(
                        selected = vaultGridMode == mode,
                        onClick = { haptics.tick(); onChangeVaultGridMode(mode) },
                        label = { Text(mode.label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = ext.accentPrimary.copy(alpha = 0.2f),
                            selectedLabelColor = ext.accentPrimary
                        )
                    )
                }
            }

            Spacer(Modifier.height(12.dp))
            HorizontalDivider(color = ext.borderSubtle)
            Spacer(Modifier.height(12.dp))

            Text(
                "Folder Scope",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FolderScopeMode.entries.forEach { mode ->
                    FilterChip(
                        selected = folderScopeMode == mode,
                        onClick = {
                            haptics.tick()
                            val nextIds = if (mode == FolderScopeMode.SPECIFIC_FOLDERS && specificFolderIds.isEmpty()) {
                                folders.map { it.id }.toSet()
                            } else specificFolderIds
                            onChangeFolderScope(mode, nextIds)
                        },
                        label = {
                            Text(
                                when (mode) {
                                    FolderScopeMode.ALL_FOLDERS -> "All Folders"
                                    FolderScopeMode.CURRENT_FOLDER -> "Current Folder"
                                    FolderScopeMode.SPECIFIC_FOLDERS -> "Pick Specific"
                                }
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = ext.accentPrimary.copy(alpha = 0.2f),
                            selectedLabelColor = ext.accentPrimary
                        )
                    )
                }
            }

            if (folderScopeMode == FolderScopeMode.SPECIFIC_FOLDERS) {
                Spacer(Modifier.height(8.dp))
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 180.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                ) {
                    LazyColumn {
                        items(folders, key = { it.id }) { folder ->
                            val checked = folder.id in specificFolderIds
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        haptics.tick()
                                        val next = if (checked) specificFolderIds - folder.id else specificFolderIds + folder.id
                                        onChangeFolderScope(FolderScopeMode.SPECIFIC_FOLDERS, next)
                                    }
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    if (checked) Icons.Rounded.CheckBox else Icons.Rounded.CheckBoxOutlineBlank,
                                    null,
                                    tint = if (checked) ext.accentPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp)
                                )
                                Icon(Icons.Rounded.Folder, null, tint = ext.accentPrimary, modifier = Modifier.size(18.dp))
                                Text(folder.name, style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                        item(key = "unfiled_scope") {
                            val checked = UNFILED_SCOPE_FOLDER_ID in specificFolderIds
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        haptics.tick()
                                        val next = if (checked) specificFolderIds - UNFILED_SCOPE_FOLDER_ID
                                        else specificFolderIds + UNFILED_SCOPE_FOLDER_ID
                                        onChangeFolderScope(FolderScopeMode.SPECIFIC_FOLDERS, next)
                                    }
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    if (checked) Icons.Rounded.CheckBox else Icons.Rounded.CheckBoxOutlineBlank,
                                    null,
                                    tint = if (checked) ext.accentPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp)
                                )
                                Icon(Icons.Rounded.Lock, null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                                Text("Unfiled Vault", style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(14.dp))
            HorizontalDivider(color = ext.borderSubtle)
            Spacer(Modifier.height(12.dp))

            Text(
                "Media Type",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                VaultFileType.entries.forEach { t ->
                    FilterChip(
                        selected = fileType == t,
                        onClick = { haptics.tick(); onChangeFileType(t) },
                        label = { Text(t.label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = ext.accentPrimary.copy(alpha = 0.2f),
                            selectedLabelColor = ext.accentPrimary
                        )
                    )
                }
            }

            Spacer(Modifier.height(14.dp))
            HorizontalDivider(color = ext.borderSubtle)
            Spacer(Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "File Size",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    formatSizeRangeReadout(sizeRange, maxSliderMb),
                    style = MaterialTheme.typography.labelMedium.merge(TextStyle(fontFeatureSettings = "tnum")),
                    fontWeight = FontWeight.Bold,
                    color = if (sizeRange.isActive) ext.accentPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                SizeBracket.entries.forEach { bracket ->
                    val selected = sizeRange.bracket == bracket &&
                        sizeRange.minBytes == bracket.minBytes &&
                        sizeRange.maxBytes == bracket.maxBytes
                    FilterChip(
                        selected = selected,
                        onClick = {
                            haptics.tick()
                            onChangeSizeRange(SizeFilterRange(bracket.minBytes, bracket.maxBytes, bracket))
                        },
                        label = { Text(bracket.label, fontSize = 11.5.sp) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = ext.accentPrimary.copy(alpha = 0.2f),
                            selectedLabelColor = ext.accentPrimary
                        )
                    )
                }
            }
            val startF = mbToSliderFraction(sizeRange.minBytes / VAULT_BYTES_PER_MB, maxSliderMb)
            val endF = sizeRange.maxBytes?.let { mbToSliderFraction(it / VAULT_BYTES_PER_MB, maxSliderMb) } ?: 1f
            RangeSlider(
                value = startF..endF,
                onValueChange = { r ->
                    val minMb = sliderFractionToMb(r.start, maxSliderMb)
                    val maxMb = sliderFractionToMb(r.endInclusive, maxSliderMb)
                    val resolvedMax = if (r.endInclusive >= 0.995f) null else maxMb * VAULT_BYTES_PER_MB
                    onChangeSizeRange(SizeFilterRange(minMb * VAULT_BYTES_PER_MB, resolvedMax, SizeBracket.ANY))
                },
                onValueChangeFinished = { haptics.tick() },
                valueRange = 0f..1f,
                colors = SliderDefaults.colors(
                    thumbColor = ext.accentPrimary,
                    activeTrackColor = ext.accentPrimary,
                    inactiveTrackColor = ext.accentPrimary.copy(alpha = 0.18f)
                )
            )
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(
                    "0 MB",
                    style = MaterialTheme.typography.labelSmall.merge(TextStyle(fontFeatureSettings = "tnum")),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    "${maxSliderMb.roundToLong()} MB",
                    style = MaterialTheme.typography.labelSmall.merge(TextStyle(fontFeatureSettings = "tnum")),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(Modifier.height(18.dp))
            Button(
                onClick = { haptics.confirm(); onDismiss() },
                colors = ButtonDefaults.buttonColors(
                    containerColor = ext.accentPrimary,
                    contentColor = ext.onAccentPrimary
                ),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().height(48.dp)
            ) {
                Text("Show $matchingCount Result${if (matchingCount == 1) "" else "s"}", fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(18.dp))
        }
    }
}
