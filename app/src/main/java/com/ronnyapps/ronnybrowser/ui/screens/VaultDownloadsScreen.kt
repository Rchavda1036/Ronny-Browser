package com.ronnyapps.ronnybrowser.ui.screens

import android.graphics.Bitmap
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.DriveFileMove
import androidx.compose.material.icons.automirrored.rounded.Label
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Audiotrack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FilterList
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.ronnyapps.ronnybrowser.R
import com.ronnyapps.ronnybrowser.RonnyBrowserApp
import com.ronnyapps.ronnybrowser.core.FormatUtils
import com.ronnyapps.ronnybrowser.core.SmartUrlUtils
import com.ronnyapps.ronnybrowser.data.local.DownloadEntity
import com.ronnyapps.ronnybrowser.data.local.DownloadStatus
import com.ronnyapps.ronnybrowser.data.local.DownloadWithTags
import com.ronnyapps.ronnybrowser.data.local.TagEntity
import com.ronnyapps.ronnybrowser.data.local.VaultFolderEntity
import com.ronnyapps.ronnybrowser.download.PublicDownloadItem
import com.ronnyapps.ronnybrowser.media.DetectedMedia
import com.ronnyapps.ronnybrowser.player.PlayerActivity
import com.ronnyapps.ronnybrowser.ui.theme.LocalRonnyColors
import com.ronnyapps.ronnybrowser.ui.theme.LocalRonnyHaptics
import com.ronnyapps.ronnybrowser.ui.theme.RonnyMotion
import com.ronnyapps.ronnybrowser.ui.theme.contrastInkFor
import com.ronnyapps.ronnybrowser.ui.theme.ronnyPressScale
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateContentSize
import com.ronnyapps.ronnybrowser.data.repository.VaultGridMode
import com.ronnyapps.ronnybrowser.ui.components.DownloadPieProgress
import com.ronnyapps.ronnybrowser.ui.components.RollingNumberText
import com.ronnyapps.ronnybrowser.ui.components.RonnyStatusPillController
import com.ronnyapps.ronnybrowser.ui.components.StatusPillTone
import com.ronnyapps.ronnybrowser.ui.icons.RonnyIcons
import com.ronnyapps.ronnybrowser.ui.theme.ronnySpecularBorder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

private enum class VaultSort(val label: String) {
    NEWEST("Newest"),
    NAME("Name"),
    SIZE("Size")
}

private const val FOLDER_FILTER_ALL = -1L
private const val FOLDER_FILTER_UNFILED = -2L
private const val FOLDER_FILTER_PUBLIC = -99L

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun VaultDownloadsScreen(
    showPublicDownloadsInMenus: Boolean,
    showThumbnails: Boolean = false,
    vaultGridMode: VaultGridMode = VaultGridMode.AUTO,
    onChangeVaultGridMode: (VaultGridMode) -> Unit = {},
    onToggleShowThumbnails: () -> Unit = {},
    initialTabQueue: Boolean = false,
    currentPageMedia: DetectedMedia? = null,
    currentPageMediaCount: Int = 0,
    onDownloadCurrentPageMedia: () -> Unit = {},
    onDismissCurrentPageMedia: () -> Unit = {},
    onOpenSourcePage: (String) -> Unit = {},
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val app = context.applicationContext as RonnyBrowserApp
    val ext = LocalRonnyColors.current
    val haptics = LocalRonnyHaptics.current
    val scope = rememberCoroutineScope()
    val sheetScrim = remember(ext.isDark) {
        Color.Black.copy(alpha = if (ext.isDark) 0.45f else 0.32f)
    }

    val completedWithTagsFlow = remember(app) { app.database.tagDao().observeCompletedWithTags() }
    val completedWithTags by completedWithTagsFlow.collectAsState(initial = emptyList())
    val allTags by app.database.tagDao().observeAllTags().collectAsState(initial = emptyList())
    val allDownloads by app.downloadEngine.allDownloads.collectAsState()
    val pendingImmediate by app.downloadEngine.pendingImmediate.collectAsState()
    val recentlyCompletedIds by app.downloadEngine.recentlyCompletedIds.collectAsState()
    val queueDb by app.downloadEngine.queuedDownloads.collectAsState()
    val activeThreadsById by app.downloadEngine.activeThreadsById.collectAsState()
    val aggregateProgress by app.downloadEngine.aggregateProgress.collectAsState()
    val folders by app.database.vaultFolderDao().observeAll().collectAsState(initial = emptyList())

    // Merge frame-1 pending items ahead of Room queue so started downloads appear instantly
    val queue = remember(queueDb, pendingImmediate) {
        val dbIds = queueDb.map { it.id }.toSet()
        val pendingOnly = pendingImmediate.values
            .filter { it.id !in dbIds && it.downloadStatus != DownloadStatus.COMPLETED }
            .sortedByDescending { it.createdAt }
        pendingOnly + queueDb
    }

    // Gentle confirm haptic whenever an active download completes while viewing Downloads
    var prevActiveCount by remember { mutableStateOf(aggregateProgress.activeCount) }
    var prevCompletedCount by remember { mutableStateOf(completedWithTags.size) }
    LaunchedEffect(aggregateProgress.activeCount, completedWithTags.size) {
        if (completedWithTags.size > prevCompletedCount && prevActiveCount > 0) {
            haptics.confirm()
        }
        prevActiveCount = aggregateProgress.activeCount
        prevCompletedCount = completedWithTags.size
    }

    // Reactive StateFlow knobs powering live compound filtering
    val searchQueryFlow = remember { MutableStateFlow("") }
    val selectedTagIdsFlow = remember { MutableStateFlow<Set<Long>>(emptySet()) }
    val tagMatchModeFlow = remember { MutableStateFlow(TagMatchMode.ANY) }
    val folderScopeModeFlow = remember { MutableStateFlow(FolderScopeMode.ALL_FOLDERS) }
    val selectedFolderFilterFlow = remember { MutableStateFlow(FOLDER_FILTER_ALL) }
    val specificFolderIdsFlow = remember { MutableStateFlow<Set<Long>>(emptySet()) }
    val sizeRangeFlow = remember { MutableStateFlow(SizeFilterRange()) }
    val fileTypeFlow = remember { MutableStateFlow(VaultFileType.ALL) }
    val sortModeFlow = remember { MutableStateFlow(VaultSort.NEWEST) }

    val searchQuery by searchQueryFlow.collectAsState()
    val selectedTagIds by selectedTagIdsFlow.collectAsState()
    val tagMatchMode by tagMatchModeFlow.collectAsState()
    val folderScopeMode by folderScopeModeFlow.collectAsState()
    val selectedFolderFilter by selectedFolderFilterFlow.collectAsState()
    val specificFolderIds by specificFolderIdsFlow.collectAsState()
    val sizeRange by sizeRangeFlow.collectAsState()
    val fileType by fileTypeFlow.collectAsState()
    val sortMode by sortModeFlow.collectAsState()

    var searchActive by remember { mutableStateOf(false) }
    var sizeFilterExpanded by remember { mutableStateOf(false) }
    var filterSheetOpen by remember { mutableStateOf(false) }
    var sortMenuOpen by remember { mutableStateOf(false) }

    var selectedIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    val multiSelectActive = selectedIds.isNotEmpty()

    var showCreateFolderDialog by remember { mutableStateOf(false) }
    var folderToRename by remember { mutableStateOf<VaultFolderEntity?>(null) }
    var folderToDelete by remember { mutableStateOf<VaultFolderEntity?>(null) }
    var itemToRename by remember { mutableStateOf<DownloadEntity?>(null) }
    var moveSheetItems by remember { mutableStateOf<List<DownloadEntity>?>(null) }
    var tagSheetTargets by remember { mutableStateOf<List<DownloadWithTags>?>(null) }
    var tagSheetManageInitial by remember { mutableStateOf(false) }
    var thumbnailPickerItem by remember { mutableStateOf<DownloadEntity?>(null) }
    var inspectorItemId by remember { mutableStateOf<String?>(null) }
    var infoItem by remember { mutableStateOf<DownloadEntity?>(null) }
    var publicItems by remember { mutableStateOf<List<PublicDownloadItem>>(emptyList()) }
    var vaultUsageBytes by remember { mutableStateOf(0L) }

    val maxSliderMb = remember(completedWithTags) { computeMaxSliderMb(completedWithTags) }

    // Import local files into Private Vault with automatic dual-layer link recovery
    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        if (uris.isNotEmpty()) {
            scope.launch {
                val targetFolder = if (selectedFolderFilter > 0L) selectedFolderFilter else null
                val (imported, restored) = app.downloadEngine.importFilesToVault(uris, targetFolder)
                haptics.confirm()
                val msg = when {
                    imported == 0 -> "No files could be imported"
                    restored > 0 -> "Imported $imported file(s) • $restored link(s) restored"
                    else -> "Imported $imported file(s) to Vault"
                }
                RonnyStatusPillController.show(
                    message = msg,
                    icon = if (imported > 0) RonnyIcons.CheckCircle else RonnyIcons.Info,
                    tone = if (imported > 0) StatusPillTone.SUCCESS else StatusPillTone.ERROR
                )
            }
        }
    }

    // Prune any deleted tag IDs from active filter state
    LaunchedEffect(allTags) {
        val validIds = allTags.map { it.id }.toSet()
        if (selectedTagIds.any { it !in validIds }) {
            selectedTagIdsFlow.value = selectedTagIds.intersect(validIds)
        }
    }

    LaunchedEffect(showPublicDownloadsInMenus) {
        if (!showPublicDownloadsInMenus && selectedFolderFilter == FOLDER_FILTER_PUBLIC) {
            selectedFolderFilterFlow.value = FOLDER_FILTER_ALL
            folderScopeModeFlow.value = FolderScopeMode.ALL_FOLDERS
        }
    }

    LaunchedEffect(completedWithTags.size, selectedFolderFilter, showPublicDownloadsInMenus) {
        vaultUsageBytes = app.vaultStorage.computeVaultUsageBytes()
        if (showPublicDownloadsInMenus && selectedFolderFilter == FOLDER_FILTER_PUBLIC) {
            publicItems = app.vaultStorage.listExportedPublicDownloads()
        }
    }

    val filterCriteriaFlow = remember {
        combine(
            combine(searchQueryFlow, selectedTagIdsFlow, tagMatchModeFlow) { q, tags, mode ->
                Triple(q, tags, mode)
            },
            combine(folderScopeModeFlow, selectedFolderFilterFlow, specificFolderIdsFlow) { scopeMode, cur, spec ->
                Triple(scopeMode, cur, spec)
            },
            combine(sizeRangeFlow, fileTypeFlow, sortModeFlow) { size, type, sort ->
                Triple(size, type, sort)
            }
        ) { (q, tags, mode), (scopeMode, cur, spec), (size, type, sort) ->
            VaultFilterResultCriteria(q, tags, mode, scopeMode, cur, spec, size, type, sort)
        }
    }

    val computedVaultFlow = remember(completedWithTagsFlow, filterCriteriaFlow) {
        combine(completedWithTagsFlow, filterCriteriaFlow) { allItems, c ->
            // 1. Scope by folder, search text, file type, and size range
            val baseFiltered = allItems.filter { entry ->
                val dl = entry.download
                val folderOk = when {
                    c.folderScopeMode == FolderScopeMode.SPECIFIC_FOLDERS -> {
                        if (c.specificFolderIds.isEmpty()) true
                        else (dl.folderId == null && UNFILED_SCOPE_FOLDER_ID in c.specificFolderIds) ||
                            (dl.folderId != null && dl.folderId in c.specificFolderIds)
                    }
                    c.currentFolderFilter == FOLDER_FILTER_ALL -> true
                    c.currentFolderFilter == FOLDER_FILTER_UNFILED -> dl.folderId == null
                    c.currentFolderFilter == FOLDER_FILTER_PUBLIC -> false
                    else -> dl.folderId == c.currentFolderFilter
                }
                if (!folderOk) return@filter false

                if (!c.sizeRange.matches(dl.totalBytes)) return@filter false

                val typeOk = when (c.fileType) {
                    VaultFileType.ALL -> true
                    VaultFileType.VIDEO -> !dl.mimeType.startsWith("audio/")
                    VaultFileType.AUDIO -> dl.mimeType.startsWith("audio/")
                }
                if (!typeOk) return@filter false

                if (c.searchQuery.isNotBlank()) {
                    val q = c.searchQuery.lowercase()
                    val titleHit = dl.title.lowercase().contains(q) || dl.fileName.lowercase().contains(q)
                    val tagHit = entry.tags.any { it.name.lowercase().contains(q) }
                    if (!titleHit && !tagHit) return@filter false
                }
                true
            }

            // 2. Live tag counts based on base-filtered scope
            val tagCounts = mutableMapOf<Long, Int>()
            baseFiltered.forEach { entry ->
                entry.tags.forEach { tag ->
                    tagCounts[tag.id] = (tagCounts[tag.id] ?: 0) + 1
                }
            }

            // 3. Apply tag filter (ANY vs ALL)
            val tagFiltered = if (c.selectedTagIds.isEmpty()) baseFiltered else {
                baseFiltered.filter { entry ->
                    val ids = entry.tags.map { it.id }.toSet()
                    if (c.tagMatchMode == TagMatchMode.ALL) {
                        c.selectedTagIds.all { it in ids }
                    } else {
                        c.selectedTagIds.any { it in ids }
                    }
                }
            }

            // 4. Sort
            val sorted = when (c.sortMode) {
                VaultSort.NEWEST -> tagFiltered.sortedByDescending { it.download.createdAt }
                VaultSort.NAME -> tagFiltered.sortedBy { it.download.title.lowercase() }
                VaultSort.SIZE -> tagFiltered.sortedByDescending { it.download.totalBytes }
            }

            VaultComputedResult(items = sorted, tagCounts = tagCounts)
        }
    }

    val computedVault by computedVaultFlow.collectAsState(initial = VaultComputedResult())
    val filteredEntries = computedVault.items
    val tagCounts = computedVault.tagCounts

    val anyFilterActive = searchQuery.isNotBlank() ||
        selectedTagIds.isNotEmpty() ||
        folderScopeMode == FolderScopeMode.SPECIFIC_FOLDERS ||
        (selectedFolderFilter != FOLDER_FILTER_ALL && selectedFolderFilter != FOLDER_FILTER_PUBLIC) ||
        sizeRange.isActive ||
        fileType != VaultFileType.ALL

    val extraFilterCount = (if (folderScopeMode == FolderScopeMode.SPECIFIC_FOLDERS) 1 else 0) +
        (if (sizeRange.isActive) 1 else 0) +
        (if (fileType != VaultFileType.ALL) 1 else 0)

    fun resetAllFilters() {
        haptics.tick()
        searchQueryFlow.value = ""
        selectedTagIdsFlow.value = emptySet()
        tagMatchModeFlow.value = TagMatchMode.ANY
        folderScopeModeFlow.value = FolderScopeMode.ALL_FOLDERS
        selectedFolderFilterFlow.value = FOLDER_FILTER_ALL
        specificFolderIdsFlow.value = emptySet()
        sizeRangeFlow.value = SizeFilterRange()
        fileTypeFlow.value = VaultFileType.ALL
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .animateContentSize(RonnyMotion.weightedIntSize())
        ) {
            // Top App Bar (normal vs Multi-Select selection bar with Select All)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (multiSelectActive) {
                    IconButton(onClick = { haptics.tap(); selectedIds = emptySet() }) {
                        Icon(RonnyIcons.Close, "Clear selection", tint = MaterialTheme.colorScheme.onBackground, modifier = Modifier.size(20.dp))
                    }
                    Text(
                        "${selectedIds.size} selected",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.weight(1f)
                    )
                    val allVisibleIds = filteredEntries.map { it.download.id }.toSet()
                    val allSelected = allVisibleIds.isNotEmpty() && allVisibleIds.all { it in selectedIds }
                    TextButton(onClick = {
                        haptics.tick()
                        selectedIds = if (allSelected) emptySet() else allVisibleIds
                    }) {
                        Icon(Icons.Rounded.DoneAll, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(if (allSelected) "None" else "Select All", fontWeight = FontWeight.SemiBold)
                    }
                    IconButton(onClick = {
                        val toExport = completedWithTags.map { it.download }.filter { it.id in selectedIds }
                        scope.launch {
                            var exported = 0
                            toExport.forEach { item ->
                                app.downloadEngine.ensureEmbeddedAndLedgerSynced(item)
                                val res = app.vaultStorage.exportToPublicDownloads(
                                    File(item.localPath), item.title, item.extension, item.mimeType
                                )
                                if (res.isSuccess) exported++
                            }
                            selectedIds = emptySet()
                            RonnyStatusPillController.show(
                                message = "Exported $exported item(s) • Links preserved",
                                icon = RonnyIcons.CheckCircle,
                                tone = StatusPillTone.SUCCESS
                            )
                        }
                    }) {
                        Icon(RonnyIcons.Upload, "Export", tint = MaterialTheme.colorScheme.onBackground, modifier = Modifier.size(20.dp))
                    }
                } else {
                    IconButton(onClick = onBack) {
                        Icon(RonnyIcons.ArrowLeft, "Back", tint = MaterialTheme.colorScheme.onBackground, modifier = Modifier.size(22.dp))
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                "Private Vault",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Icon(RonnyIcons.Lock, null, tint = ext.accentPrimary, modifier = Modifier.size(15.dp))
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            RollingNumberText(
                                text = "${completedWithTags.size}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                " offline files • ${FormatUtils.formatBytes(vaultUsageBytes)} hidden",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    // Quick Eye-Icon Toggle for Vault Thumbnails (OFF by default for privacy)
                    IconButton(
                        onClick = {
                            haptics.tap()
                            onToggleShowThumbnails()
                        },
                        modifier = Modifier.size(38.dp)
                    ) {
                        Icon(
                            if (showThumbnails) RonnyIcons.Eye else RonnyIcons.EyeOff,
                            contentDescription = if (showThumbnails) "Hide Thumbnails" else "Show Thumbnails",
                            tint = if (showThumbnails) ext.accentPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                    // Search icon & Download Settings (Tune) icon ALWAYS side-by-side!
                    IconButton(
                        onClick = {
                            haptics.tap()
                            searchActive = !searchActive
                            if (!searchActive) searchQueryFlow.value = ""
                        },
                        modifier = Modifier.size(38.dp)
                    ) {
                        Icon(
                            RonnyIcons.Search,
                            contentDescription = "Search",
                            tint = if (searchActive) ext.accentPrimary else MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    IconButton(
                        onClick = {
                            haptics.tap()
                            filterSheetOpen = true
                        },
                        modifier = Modifier.size(38.dp)
                    ) {
                        Icon(
                            RonnyIcons.SlidersHorizontal,
                            contentDescription = "Download & Vault Settings",
                            tint = if (extraFilterCount > 0 || vaultGridMode != VaultGridMode.AUTO || sortMode != VaultSort.NEWEST) {
                                ext.accentPrimary
                            } else {
                                MaterialTheme.colorScheme.onBackground
                            },
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Box {
                        IconButton(
                            onClick = { sortMenuOpen = true },
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(Icons.Rounded.MoreVert, "Vault Actions", tint = MaterialTheme.colorScheme.onBackground, modifier = Modifier.size(20.dp))
                        }
                        DropdownMenu(expanded = sortMenuOpen, onDismissRequest = { sortMenuOpen = false }) {
                            DropdownMenuItem(
                                text = { Text("New Folder") },
                                leadingIcon = { Icon(RonnyIcons.FolderPlus, null, modifier = Modifier.size(18.dp)) },
                                onClick = {
                                    sortMenuOpen = false
                                    showCreateFolderDialog = true
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Import Files to Vault") },
                                leadingIcon = { Icon(RonnyIcons.Download, null, modifier = Modifier.size(18.dp)) },
                                onClick = {
                                    sortMenuOpen = false
                                    importLauncher.launch(arrayOf("video/*", "audio/*"))
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Sort & Grid Settings") },
                                leadingIcon = { Icon(RonnyIcons.SlidersHorizontal, null, modifier = Modifier.size(18.dp)) },
                                onClick = {
                                    sortMenuOpen = false
                                    filterSheetOpen = true
                                }
                            )
                        }
                    }
                }
            }

            // Prominent "Currently Playing on Page" Prompt Card
            currentPageMedia?.let { media ->
                val promptShape = RoundedCornerShape(18.dp)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                        .animateContentSize(RonnyMotion.weightedIntSize())
                        .clip(promptShape)
                        .background(ext.accentPrimary.copy(alpha = 0.12f))
                        .ronnySpecularBorder(promptShape, width = 0.75.dp, accentGlow = ext.accentPrimary.copy(alpha = 0.35f))
                        .padding(14.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(ext.accentPrimary.copy(alpha = 0.2f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(RonnyIcons.Video, null, tint = ext.accentPrimary, modifier = Modifier.size(20.dp))
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                if (currentPageMediaCount > 1) "Currently Playing ($currentPageMediaCount streams)"
                                else "Currently Playing on Page",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = ext.accentPrimary
                            )
                            Text(
                                media.title,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            val host = SmartUrlUtils.extractDisplayUrl(media.pageUrl)
                            val qual = listOf(media.formatBadge, media.resolutionLabel, host)
                                .filter { it.isNotBlank() }
                                .joinToString(" • ")
                            Text(
                                qual,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        IconButton(onClick = onDismissCurrentPageMedia, modifier = Modifier.size(28.dp)) {
                            Icon(RonnyIcons.Close, "Dismiss", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(16.dp))
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Button(
                        onClick = onDownloadCurrentPageMedia,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ext.accentPrimary,
                            contentColor = ext.onAccentPrimary
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().height(42.dp)
                    ) {
                        Icon(RonnyIcons.Download, null, modifier = Modifier.size(17.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Download Now", fontWeight = FontWeight.Bold)
                    }
                }
            }

            AnimatedVisibility(
                visible = searchActive,
                enter = expandVertically(RonnyMotion.weightedIntSize()) + fadeIn(RonnyMotion.ScreenFade),
                exit = shrinkVertically(RonnyMotion.weightedIntSize()) + fadeOut(RonnyMotion.ScreenFade)
            ) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQueryFlow.value = it },
                    placeholder = { Text("Search filename or tag...") },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQueryFlow.value = "" }) {
                                Icon(RonnyIcons.Close, "Clear search", modifier = Modifier.size(17.dp))
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp)
                )
            }

            // Unified Aloha-Style Downloads / Private Vault (Active, Paused, Failed & Completed together)
            val visibleQueueItems = remember(
                queue, folderScopeMode, selectedFolderFilter, specificFolderIds, searchQuery, fileType
            ) {
                queue.filter { dl ->
                    val folderOk = when {
                        folderScopeMode == FolderScopeMode.SPECIFIC_FOLDERS -> {
                            if (specificFolderIds.isEmpty()) true
                            else (dl.folderId == null && UNFILED_SCOPE_FOLDER_ID in specificFolderIds) ||
                                (dl.folderId != null && dl.folderId in specificFolderIds)
                        }
                        selectedFolderFilter == FOLDER_FILTER_ALL -> true
                        selectedFolderFilter == FOLDER_FILTER_UNFILED -> dl.folderId == null
                        selectedFolderFilter == FOLDER_FILTER_PUBLIC -> false
                        else -> dl.folderId == selectedFolderFilter
                    }
                    if (!folderOk) return@filter false
                    val typeOk = when (fileType) {
                        VaultFileType.ALL -> true
                        VaultFileType.VIDEO -> !dl.mimeType.startsWith("audio/")
                        VaultFileType.AUDIO -> dl.mimeType.startsWith("audio/")
                    }
                    if (!typeOk) return@filter false
                    if (searchQuery.isNotBlank()) {
                        val q = searchQuery.lowercase()
                        if (!dl.title.lowercase().contains(q) && !dl.fileName.lowercase().contains(q)) {
                            return@filter false
                        }
                    }
                    true
                }
            }

            Column(modifier = Modifier.weight(1f).fillMaxWidth()) {
                // A. Live Tag Filter Strip (All + custom tags with live counts + ANY/ALL + Manage)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 2.dp),
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FilterChip(
                        selected = selectedTagIds.isEmpty(),
                        onClick = {
                            haptics.tick()
                            selectedTagIdsFlow.value = emptySet()
                        },
                        leadingIcon = {
                            Icon(RonnyIcons.Tag, null, modifier = Modifier.size(14.dp))
                        },
                        label = { Text("All Tags", fontSize = 12.sp) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = ext.accentPrimary.copy(alpha = 0.2f),
                            selectedLabelColor = ext.accentPrimary
                        )
                    )

                    if (selectedTagIds.size > 1) {
                        FilterChip(
                            selected = true,
                            onClick = {
                                haptics.tick()
                                tagMatchModeFlow.value = if (tagMatchMode == TagMatchMode.ANY) TagMatchMode.ALL else TagMatchMode.ANY
                            },
                            label = {
                                Text(
                                    tagMatchMode.label,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = ext.accentPrimary,
                                selectedLabelColor = ext.onAccentPrimary
                            )
                        )
                    }

                    allTags.forEach { tag ->
                        val isSel = tag.id in selectedTagIds
                        val tagColor = parseTagColor(tag.colorHex, ext.accentPrimary)
                        val count = tagCounts[tag.id] ?: 0
                        FilterChip(
                            selected = isSel,
                            onClick = {
                                haptics.tick()
                                selectedTagIdsFlow.value = if (isSel) selectedTagIds - tag.id else selectedTagIds + tag.id
                            },
                            leadingIcon = {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(tagColor)
                                )
                            },
                            label = { Text("${tag.name} ($count)", fontSize = 12.sp) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = tagColor.copy(alpha = 0.22f),
                                selectedLabelColor = MaterialTheme.colorScheme.onSurface
                            )
                        )
                    }

                    FilterChip(
                        selected = false,
                        onClick = {
                            haptics.tap()
                            tagSheetManageInitial = true
                            tagSheetTargets = emptyList()
                        },
                        leadingIcon = { Icon(RonnyIcons.Plus, null, modifier = Modifier.size(14.dp)) },
                        label = { Text(if (allTags.isEmpty()) "New Tag" else "Tags", fontSize = 12.sp) }
                    )
                }

                // B. Folder Chips + Folder Scope / Size / Filter Row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 2.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val scopeLabel = when {
                        folderScopeMode == FolderScopeMode.SPECIFIC_FOLDERS && specificFolderIds.isNotEmpty() ->
                            "${specificFolderIds.size} Folders"
                        folderScopeMode == FolderScopeMode.CURRENT_FOLDER && selectedFolderFilter > 0 ->
                            folders.firstOrNull { it.id == selectedFolderFilter }?.name ?: "Current"
                        else -> "All Folders"
                    }
                    FilterChip(
                        selected = folderScopeMode == FolderScopeMode.SPECIFIC_FOLDERS,
                        onClick = {
                            haptics.tap()
                            filterSheetOpen = true
                        },
                        leadingIcon = {
                            Icon(RonnyIcons.Filter, null, modifier = Modifier.size(14.dp))
                        },
                        label = { Text(scopeLabel, fontSize = 12.sp) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = ext.accentPrimary.copy(alpha = 0.2f),
                            selectedLabelColor = ext.accentPrimary
                        )
                    )

                    FilterChip(
                        selected = sizeRange.isActive || sizeFilterExpanded,
                        onClick = {
                            haptics.tick()
                            sizeFilterExpanded = !sizeFilterExpanded
                        },
                        leadingIcon = { Icon(RonnyIcons.SlidersHorizontal, null, modifier = Modifier.size(14.dp)) },
                        label = {
                            Text(
                                if (sizeRange.isActive) formatSizeRangeReadout(sizeRange, maxSliderMb) else "Size",
                                fontSize = 12.sp
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = ext.accentPrimary.copy(alpha = 0.2f),
                            selectedLabelColor = ext.accentPrimary
                        )
                    )

                    val allCount = completedWithTags.size + queue.size
                    FilterChip(
                        selected = folderScopeMode != FolderScopeMode.SPECIFIC_FOLDERS && selectedFolderFilter == FOLDER_FILTER_ALL,
                        onClick = {
                            haptics.tick()
                            folderScopeModeFlow.value = FolderScopeMode.ALL_FOLDERS
                            selectedFolderFilterFlow.value = FOLDER_FILTER_ALL
                        },
                        label = { Text("All ($allCount)", fontSize = 12.sp) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = ext.accentPrimary.copy(alpha = 0.2f),
                            selectedLabelColor = ext.accentPrimary
                        )
                    )
                    folders.forEach { folder ->
                        val count = completedWithTags.count { it.download.folderId == folder.id } +
                            queue.count { it.folderId == folder.id }
                        var folderMenuOpen by remember { mutableStateOf(false) }
                        Box {
                            FilterChip(
                                selected = folderScopeMode != FolderScopeMode.SPECIFIC_FOLDERS && selectedFolderFilter == folder.id,
                                onClick = {
                                    haptics.tick()
                                    if (folderScopeMode != FolderScopeMode.SPECIFIC_FOLDERS && selectedFolderFilter == folder.id) {
                                        folderMenuOpen = true
                                    } else {
                                        folderScopeModeFlow.value = FolderScopeMode.CURRENT_FOLDER
                                        selectedFolderFilterFlow.value = folder.id
                                    }
                                },
                                leadingIcon = { Icon(RonnyIcons.Folder, null, modifier = Modifier.size(14.dp)) },
                                label = { Text("${folder.name} ($count)", fontSize = 12.sp) }
                            )
                            DropdownMenu(expanded = folderMenuOpen, onDismissRequest = { folderMenuOpen = false }) {
                                DropdownMenuItem(
                                    text = { Text("Rename Folder") },
                                    leadingIcon = { Icon(Icons.Rounded.Edit, null) },
                                    onClick = { folderMenuOpen = false; folderToRename = folder }
                                )
                                DropdownMenuItem(
                                    text = { Text("Delete Folder", color = MaterialTheme.colorScheme.error) },
                                    leadingIcon = { Icon(RonnyIcons.Trash, null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp)) },
                                    onClick = { folderMenuOpen = false; folderToDelete = folder }
                                )
                            }
                        }
                    }
                    val unfiledCount = completedWithTags.count { it.download.folderId == null } +
                        queue.count { it.folderId == null }
                    FilterChip(
                        selected = folderScopeMode != FolderScopeMode.SPECIFIC_FOLDERS && selectedFolderFilter == FOLDER_FILTER_UNFILED,
                        onClick = {
                            haptics.tick()
                            folderScopeModeFlow.value = FolderScopeMode.CURRENT_FOLDER
                            selectedFolderFilterFlow.value = FOLDER_FILTER_UNFILED
                        },
                        label = { Text("Unfiled ($unfiledCount)", fontSize = 12.sp) }
                    )

                    if (showPublicDownloadsInMenus) {
                        FilterChip(
                            selected = selectedFolderFilter == FOLDER_FILTER_PUBLIC,
                            onClick = {
                                haptics.tick()
                                folderScopeModeFlow.value = FolderScopeMode.CURRENT_FOLDER
                                selectedFolderFilterFlow.value = FOLDER_FILTER_PUBLIC
                            },
                            leadingIcon = {
                                Icon(Icons.Rounded.Public, null, tint = ext.warningAccent, modifier = Modifier.size(16.dp))
                            },
                            label = { Text("Public Downloads (Device)", color = ext.warningAccent, fontSize = 12.sp) }
                        )
                    }

                    if (extraFilterCount > 0) {
                        FilterChip(
                            selected = true,
                            onClick = { haptics.tap(); filterSheetOpen = true },
                            label = { Text("Filters ($extraFilterCount)", fontSize = 12.sp) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = ext.accentPrimary.copy(alpha = 0.2f),
                                selectedLabelColor = ext.accentPrimary
                            )
                        )
                    }
                }

                // C. Expandable Inline Size Filter Row
                AnimatedVisibility(
                    visible = sizeFilterExpanded,
                    enter = expandVertically(RonnyMotion.weightedIntSize()) + fadeIn(RonnyMotion.ScreenFade),
                    exit = shrinkVertically(RonnyMotion.weightedIntSize()) + fadeOut(RonnyMotion.ScreenFade)
                ) {
                    VaultInlineSizeFilterPanel(
                        sizeRange = sizeRange,
                        maxSliderMb = maxSliderMb,
                        accent = ext.accentPrimary,
                        onChangeRange = { next -> sizeRangeFlow.value = next }
                    )
                }

                // D. Active Filter Summary Strip with Rolling Counter & One-Tap Reset
                AnimatedVisibility(
                    visible = anyFilterActive && selectedFolderFilter != FOLDER_FILTER_PUBLIC,
                    enter = expandVertically(RonnyMotion.weightedIntSize()) + fadeIn(RonnyMotion.ScreenFade),
                    exit = shrinkVertically(RonnyMotion.weightedIntSize()) + fadeOut(RonnyMotion.ScreenFade)
                ) {
                    val detailParts = buildList {
                        if (selectedTagIds.isNotEmpty()) {
                            val names = allTags.filter { it.id in selectedTagIds }.joinToString(", ") { it.name }
                            if (names.isNotBlank()) add("Tag: $names")
                        }
                        if (folderScopeMode == FolderScopeMode.SPECIFIC_FOLDERS && specificFolderIds.isNotEmpty()) {
                            add("${specificFolderIds.size} selected folders")
                        }
                        if (sizeRange.isActive) {
                            add(formatSizeRangeReadout(sizeRange, maxSliderMb))
                        }
                        if (fileType != VaultFileType.ALL) {
                            add(fileType.label)
                        }
                        if (searchQuery.isNotBlank()) {
                            add("\"$searchQuery\"")
                        }
                    }
                    val summaryShape = RoundedCornerShape(12.dp)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 4.dp)
                            .clip(summaryShape)
                            .background(ext.accentPrimary.copy(alpha = 0.12f))
                            .ronnySpecularBorder(summaryShape, width = 0.75.dp, accentGlow = ext.accentPrimary.copy(alpha = 0.3f))
                            .padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RollingNumberText(
                                text = "${filteredEntries.size + visibleQueueItems.size}",
                                style = MaterialTheme.typography.labelSmall,
                                color = ext.accentPrimary,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = buildString {
                                    val total = filteredEntries.size + visibleQueueItems.size
                                    append(if (total == 1) " result" else " results")
                                    if (detailParts.isNotEmpty()) {
                                        append(" • ")
                                        append(detailParts.joinToString(" • "))
                                    }
                                },
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                        }
                        TextButton(
                            onClick = { resetAllFilters() },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp)
                        ) {
                            Text("Reset", fontWeight = FontWeight.Bold, color = ext.accentPrimary, fontSize = 12.sp)
                        }
                    }
                }

                AnimatedContent(
                    targetState = selectedFolderFilter == FOLDER_FILTER_PUBLIC,
                    transitionSpec = {
                        fadeIn(RonnyMotion.ScreenFade) togetherWith fadeOut(RonnyMotion.ScreenFade)
                    },
                    modifier = Modifier.weight(1f),
                    label = "vault_folder_switch"
                ) { showingPublic ->
                    if (showPublicDownloadsInMenus && showingPublic) {
                        if (publicItems.isEmpty()) {
                            EmptyStateBox(
                                Icons.Rounded.Public,
                                "No Exported Public Files",
                                "Files you explicitly export from Downloads appear in Downloads/RonnyBrowser."
                            )
                        } else {
                            LazyColumn(
                                modifier = Modifier.fillMaxSize().navigationBarsPadding(),
                                contentPadding = PaddingValues(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                items(publicItems, key = { it.uriString }) { item ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .ronnyPressScale(0.97f)
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(MaterialTheme.colorScheme.surfaceContainer)
                                            .border(1.dp, ext.warningAccent.copy(alpha = 0.4f), RoundedCornerShape(14.dp))
                                            .clickable {
                                                haptics.tap()
                                                PlayerActivity.launch(context, item.uriString, item.name, isLocal = true)
                                            }
                                            .padding(14.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(Icons.Rounded.Public, null, tint = ext.warningAccent)
                                        Spacer(Modifier.width(12.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                item.name,
                                                fontWeight = FontWeight.SemiBold,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                "Public Device Storage • ${FormatUtils.formatBytes(item.sizeBytes)}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = ext.warningAccent
                                            )
                                        }
                                        Icon(Icons.Rounded.PlayArrow, "Play", tint = ext.accentPrimary)
                                    }
                                }
                            }
                        }
                    } else if (filteredEntries.isEmpty() && visibleQueueItems.isEmpty()) {
                        EmptyStateBox(
                            if (anyFilterActive) RonnyIcons.Filter else RonnyIcons.Lock,
                            if (anyFilterActive) "No Matching Files" else "No Downloads Yet",
                            if (anyFilterActive) "Try widening your tag, folder scope, or size filter — or tap Reset above."
                            else "Active downloads, failed retries, and offline Vault files all appear together right here."
                        )
                    } else {
                        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                            val cols = vaultGridMode.fixedColumns ?: when {
                                maxWidth >= 840.dp -> 4
                                maxWidth >= 600.dp -> 3
                                else -> 2
                            }
                            val isCompactMatrix = vaultGridMode.compactMatrix
                            LazyVerticalGrid(
                                columns = GridCells.Fixed(cols),
                                contentPadding = PaddingValues(
                                    start = if (isCompactMatrix) 10.dp else 16.dp,
                                    end = if (isCompactMatrix) 10.dp else 16.dp,
                                    top = 8.dp,
                                    bottom = if (multiSelectActive) 104.dp else 32.dp
                                ),
                                verticalArrangement = Arrangement.spacedBy(if (isCompactMatrix) 6.dp else 12.dp),
                                horizontalArrangement = Arrangement.spacedBy(if (isCompactMatrix) 6.dp else 12.dp),
                                modifier = Modifier.fillMaxSize().navigationBarsPadding()
                            ) {
                                // Live aggregate speed banner when 1+ downloads are active
                                if (aggregateProgress.activeCount > 0 && visibleQueueItems.isNotEmpty()) {
                                    item(
                                        key = "live_telemetry_banner",
                                        span = { GridItemSpan(maxLineSpan) }
                                    ) {
                                        val totalActiveThreads = activeThreadsById.values.sum()
                                        val bannerShape = RoundedCornerShape(14.dp)
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .animateItem(
                                                    fadeInSpec = RonnyMotion.SmoothEase,
                                                    placementSpec = RonnyMotion.weightedIntOffset(),
                                                    fadeOutSpec = RonnyMotion.SmoothEase
                                                )
                                                .clip(bannerShape)
                                                .background(ext.accentPrimary.copy(alpha = 0.12f))
                                                .ronnySpecularBorder(bannerShape, width = 0.75.dp, accentGlow = ext.accentPrimary.copy(alpha = 0.35f))
                                                .padding(horizontal = 14.dp, vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Column {
                                                Text(
                                                    "${aggregateProgress.activeCount} active download${if (aggregateProgress.activeCount == 1) "" else "s"}",
                                                    style = MaterialTheme.typography.labelLarge,
                                                    fontWeight = FontWeight.Bold,
                                                    color = MaterialTheme.colorScheme.onSurface
                                                )
                                                if (totalActiveThreads > 0) {
                                                    Text(
                                                        "$totalActiveThreads active threads • Turbo engine",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                            }
                                            RollingNumberText(
                                                text = FormatUtils.formatSpeed(aggregateProgress.totalSpeedBytesPerSec),
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = ext.accentPrimary
                                            )
                                        }
                                    }
                                }

                                // Aloha-style inline Active, Paused & Failed Download Cards right at the top
                                items(
                                    items = visibleQueueItems,
                                    key = { it.id },
                                    span = { GridItemSpan(maxLineSpan) }
                                ) { dlItem ->
                                    QueueDownloadRow(
                                        item = dlItem,
                                        activeThreads = activeThreadsById[dlItem.id] ?: 0,
                                        accent = ext.accentPrimary,
                                        modifier = Modifier.animateItem(
                                            fadeInSpec = RonnyMotion.SmoothEase,
                                            placementSpec = RonnyMotion.weightedIntOffset(),
                                            fadeOutSpec = RonnyMotion.SmoothEase
                                        ),
                                        onInspect = { haptics.tap(); inspectorItemId = dlItem.id },
                                        onPause = { haptics.tap(); app.downloadEngine.pause(dlItem.id) },
                                        onResume = { haptics.tap(); app.downloadEngine.resume(dlItem.id) },
                                        onCancel = { haptics.tap(); app.downloadEngine.cancel(dlItem.id) }
                                    )
                                }

                                // Completed Private Vault Cards (same key = id for smooth in-place morph!)
                                items(filteredEntries, key = { it.download.id }) { entry ->
                                    val item = entry.download
                                    val isSelected = item.id in selectedIds
                                    val isNew = item.id in recentlyCompletedIds
                                    val folderName = remember(folders, item.folderId) {
                                        folders.firstOrNull { it.id == item.folderId }?.name ?: "Unfiled"
                                    }
                                    VaultVideoCard(
                                        item = item,
                                        tags = entry.tags,
                                        folderName = folderName,
                                        showThumbnails = showThumbnails,
                                        compactMatrix = isCompactMatrix,
                                        selected = isSelected,
                                        isNew = isNew,
                                        accent = ext.accentPrimary,
                                        modifier = Modifier.animateItem(
                                            fadeInSpec = RonnyMotion.SmoothEase,
                                            placementSpec = RonnyMotion.weightedIntOffset(),
                                            fadeOutSpec = RonnyMotion.SmoothEase
                                        ),
                                        onClick = {
                                            haptics.tap()
                                            if (multiSelectActive) {
                                                selectedIds = if (isSelected) selectedIds - item.id else selectedIds + item.id
                                            } else {
                                                app.downloadEngine.markNewBadgeSeen(item.id)
                                                PlayerActivity.launch(
                                                    context = context,
                                                    url = item.localPath,
                                                    title = item.title,
                                                    isLocal = true,
                                                    videoId = item.id
                                                )
                                            }
                                        },
                                        onLongClick = {
                                            haptics.tap()
                                            selectedIds = if (isSelected) selectedIds - item.id else selectedIds + item.id
                                        },
                                        onOpenSourcePage = {
                                            item.effectiveSourcePageUrl?.takeIf { it.isNotBlank() }?.let(onOpenSourcePage)
                                        },
                                        onShowInfo = {
                                            infoItem = item
                                        },
                                        onAssignTags = {
                                            tagSheetManageInitial = false
                                            tagSheetTargets = listOf(entry)
                                        },
                                        onRename = { itemToRename = item },
                                        onSetCustomThumbnail = { thumbnailPickerItem = item },
                                        onMove = { moveSheetItems = listOf(item) },
                                        onExportPublic = {
                                            scope.launch {
                                                app.downloadEngine.ensureEmbeddedAndLedgerSynced(item)
                                                val res = app.vaultStorage.exportToPublicDownloads(
                                                    File(item.localPath), item.title, item.extension, item.mimeType
                                                )
                                                res.fold(
                                                    onSuccess = {
                                                        haptics.confirm()
                                                        RonnyStatusPillController.show(
                                                            message = "Exported to $it",
                                                            tone = StatusPillTone.SUCCESS
                                                        )
                                                    },
                                                    onFailure = {
                                                        RonnyStatusPillController.show(
                                                            message = "Export failed: ${it.message}",
                                                            tone = StatusPillTone.ERROR
                                                        )
                                                    }
                                                )
                                            }
                                        },
                                        onDelete = { app.downloadEngine.deleteVaultItems(listOf(item.id)) }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Sleek floating Bulk Action Bar for Multi-Select Mode (GPU slide + fade)
        AnimatedVisibility(
            visible = multiSelectActive,
            enter = slideInVertically(RonnyMotion.impactIntOffset()) { it } + fadeIn(RonnyMotion.ScreenFade),
            exit = slideOutVertically(RonnyMotion.weightedIntOffset()) { it } + fadeOut(RonnyMotion.ScreenFade),
            modifier = Modifier.align(Alignment.BottomCenter)
        ) {
            VaultFloatingBulkActionBar(
                selectedCount = selectedIds.size,
                accent = ext.accentPrimary,
                onTag = {
                    val targets = completedWithTags.filter { it.download.id in selectedIds }
                    tagSheetManageInitial = false
                    tagSheetTargets = targets
                },
                onMove = {
                    moveSheetItems = completedWithTags.map { it.download }.filter { it.id in selectedIds }
                },
                onDelete = {
                    app.downloadEngine.deleteVaultItems(selectedIds.toList())
                    haptics.confirm()
                    selectedIds = emptySet()
                }
            )
        }
    }

    if (showCreateFolderDialog) {
        FolderNameDialog("New Vault Folder", "", { showCreateFolderDialog = false }) { name ->
            scope.launch(Dispatchers.IO) {
                app.database.vaultFolderDao().insert(VaultFolderEntity(name = name))
            }
            showCreateFolderDialog = false
        }
    }

    folderToRename?.let { folder ->
        FolderNameDialog("Rename Folder", folder.name, { folderToRename = null }) { name ->
            scope.launch(Dispatchers.IO) {
                app.database.vaultFolderDao().update(folder.copy(name = name))
            }
            folderToRename = null
        }
    }

    folderToDelete?.let { folder ->
        AlertDialog(
            onDismissRequest = { folderToDelete = null },
            title = { Text("Delete \"${folder.name}\"?") },
            text = { Text("Videos inside will NOT be deleted — they move safely to Unfiled Vault.") },
            dismissButton = { TextButton(onClick = { folderToDelete = null }) { Text("Cancel") } },
            confirmButton = {
                TextButton(onClick = {
                    scope.launch(Dispatchers.IO) {
                        app.database.downloadDao().unfileFolder(folder.id)
                        app.database.vaultFolderDao().delete(folder)
                        if (selectedFolderFilter == folder.id) {
                            selectedFolderFilterFlow.value = FOLDER_FILTER_ALL
                            folderScopeModeFlow.value = FolderScopeMode.ALL_FOLDERS
                        }
                        if (folder.id in specificFolderIds) {
                            specificFolderIdsFlow.value = specificFolderIds - folder.id
                        }
                    }
                    folderToDelete = null
                }) { Text("Delete Folder", color = MaterialTheme.colorScheme.error) }
            }
        )
    }

    itemToRename?.let { item ->
        FolderNameDialog("Rename Media", item.title, { itemToRename = null }) { name ->
            scope.launch(Dispatchers.IO) { app.database.downloadDao().renameTitle(item.id, name) }
            itemToRename = null
        }
    }

    // Assign Tags / Manage Tags Modal Bottom Sheet (Single & Bulk tri-state)
    tagSheetTargets?.let { targets ->
        AssignTagsSheet(
            targetItems = targets,
            allTags = allTags,
            tagDao = app.database.tagDao(),
            scrimColor = sheetScrim,
            initialManageMode = tagSheetManageInitial,
            onDismiss = { tagSheetTargets = null },
            onApplied = {
                tagSheetTargets = null
                if (targets.size > 1) {
                    selectedIds = emptySet()
                }
                RonnyStatusPillController.show(
                    message = if (targets.size > 1) "Tags updated for ${targets.size} files" else "Tags updated",
                    tone = StatusPillTone.SUCCESS
                )
            }
        )
    }

    // Download & Vault Settings Sheet (Sorting + 15x6 Grid + Folder Scope + Media Type + Size Filter)
    if (filterSheetOpen) {
        VaultCompoundFilterSheet(
            folders = folders,
            folderScopeMode = folderScopeMode,
            specificFolderIds = specificFolderIds,
            fileType = fileType,
            sizeRange = sizeRange,
            maxSliderMb = maxSliderMb,
            matchingCount = filteredEntries.size,
            scrimColor = sheetScrim,
            sortLabels = VaultSort.entries.map { it.label },
            selectedSortIndex = sortMode.ordinal,
            onSelectSortIndex = { idx ->
                VaultSort.entries.getOrNull(idx)?.let { sortModeFlow.value = it }
            },
            vaultGridMode = vaultGridMode,
            onChangeVaultGridMode = onChangeVaultGridMode,
            onChangeFolderScope = { mode, ids ->
                folderScopeModeFlow.value = mode
                specificFolderIdsFlow.value = ids
                if (mode == FolderScopeMode.ALL_FOLDERS) {
                    selectedFolderFilterFlow.value = FOLDER_FILTER_ALL
                }
            },
            onChangeFileType = { fileTypeFlow.value = it },
            onChangeSizeRange = { sizeRangeFlow.value = it },
            onResetAll = { resetAllFilters() },
            onDismiss = { filterSheetOpen = false }
        )
    }

    moveSheetItems?.let { itemsToMove ->
        ModalBottomSheet(
            onDismissRequest = { moveSheetItems = null },
            sheetMaxWidth = 480.dp,
            scrimColor = sheetScrim,
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
            contentColor = MaterialTheme.colorScheme.onSurface
        ) {
            Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp).navigationBarsPadding()) {
                Text(
                    "Move ${itemsToMove.size} item(s) to...",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(bottom = 12.dp)
                )
                folders.forEach { folder ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable {
                                haptics.confirm()
                                scope.launch(Dispatchers.IO) {
                                    app.database.downloadDao().moveToFolder(itemsToMove.map { it.id }, folder.id)
                                }
                                selectedIds = emptySet()
                                moveSheetItems = null
                            }
                            .padding(horizontal = 12.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(RonnyIcons.Folder, null, tint = ext.accentPrimary, modifier = Modifier.size(20.dp))
                        Text(folder.name, style = MaterialTheme.typography.bodyLarge)
                    }
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable {
                            haptics.confirm()
                            scope.launch(Dispatchers.IO) {
                                app.database.downloadDao().moveToFolder(itemsToMove.map { it.id }, null)
                            }
                            selectedIds = emptySet()
                            moveSheetItems = null
                        }
                        .padding(horizontal = 12.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(RonnyIcons.Lock, null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(20.dp))
                    Text("Unfiled Vault (Private)", style = MaterialTheme.typography.bodyLarge)
                }

                // Mandatory Safety Toggle: Public Downloads hidden when setting is OFF!
                if (showPublicDownloadsInMenus) {
                    Spacer(Modifier.height(6.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(ext.warningAccent.copy(alpha = 0.14f))
                            .border(1.dp, ext.warningAccent.copy(alpha = 0.4f), RoundedCornerShape(12.dp))
                            .clickable {
                                haptics.confirm()
                                scope.launch {
                                    var movedCount = 0
                                    itemsToMove.forEach { item ->
                                        // Layer A + B survival: embed MP4 tags & sync ledger right before moving out
                                        app.downloadEngine.ensureEmbeddedAndLedgerSynced(item)
                                        val res = app.vaultStorage.exportToPublicDownloads(
                                            File(item.localPath),
                                            item.title,
                                            item.extension,
                                            item.mimeType,
                                            deleteSourceAfterExport = true
                                        )
                                        if (res.isSuccess) {
                                            withContext(Dispatchers.IO) {
                                                app.vaultStorage.deleteFileAndThumb("", item.thumbnailPath)
                                                // Note: download_source_ledger intentionally stays intact!
                                                app.database.downloadDao().deleteById(item.id)
                                            }
                                            movedCount++
                                        }
                                    }
                                    selectedIds = emptySet()
                                    moveSheetItems = null
                                    RonnyStatusPillController.show(
                                        message = "Moved $movedCount item(s) to Public Downloads",
                                        tone = StatusPillTone.SUCCESS
                                    )
                                }
                            }
                            .padding(horizontal = 12.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(Icons.Rounded.Public, null, tint = ext.warningAccent)
                        Column {
                            Text(
                                "Public Downloads (Device)",
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.Bold,
                                color = ext.warningAccent
                            )
                            Text(
                                "Visible to Gallery & external apps",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
                Spacer(Modifier.height(18.dp))
            }
        }
    }

    // Custom Thumbnail Frame Picker Modal Sheet (uses MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
    thumbnailPickerItem?.let { targetItem ->
        CustomThumbnailPickerSheet(
            item = targetItem,
            app = app,
            scrimColor = sheetScrim,
            onDismiss = { thumbnailPickerItem = null },
            onSaved = {
                haptics.confirm()
                thumbnailPickerItem = null
                RonnyStatusPillController.show(
                    message = if (showThumbnails) "Custom thumbnail saved"
                    else "Thumbnail saved • Tap eye icon to view",
                    tone = StatusPillTone.SUCCESS
                )
            }
        )
    }

    // Live Download Inspector (`i` Sheet) with rolling odometer digits
    inspectorItemId?.let { id ->
        val dl = queue.firstOrNull { it.id == id } ?: allDownloads.firstOrNull { it.id == id }
        if (dl == null) {
            inspectorItemId = null
        } else {
            DownloadInspectorSheet(
                item = dl,
                activeThreads = activeThreadsById[dl.id] ?: 0,
                scrimColor = sheetScrim,
                onPause = { haptics.tap(); app.downloadEngine.pause(dl.id) },
                onResume = { haptics.tap(); app.downloadEngine.resume(dl.id) },
                onCancel = { haptics.tap(); app.downloadEngine.cancel(dl.id); inspectorItemId = null },
                onOpenSourcePage = { url -> inspectorItemId = null; onOpenSourcePage(url) },
                onDismiss = { inspectorItemId = null }
            )
        }
    }

    // Vault File Details / Info Sheet (clickable source domain, download link, SHA-256 fingerprint)
    infoItem?.let { dl ->
        val folderName = remember(folders, dl.folderId) {
            folders.firstOrNull { it.id == dl.folderId }?.name ?: "Unfiled"
        }
        VaultFileInfoSheet(
            item = dl,
            folderName = folderName,
            scrimColor = sheetScrim,
            onOpenSourcePage = { url -> infoItem = null; onOpenSourcePage(url) },
            onDismiss = { infoItem = null }
        )
    }
}

private data class VaultFilterResultCriteria(
    val searchQuery: String,
    val selectedTagIds: Set<Long>,
    val tagMatchMode: TagMatchMode,
    val folderScopeMode: FolderScopeMode,
    val currentFolderFilter: Long,
    val specificFolderIds: Set<Long>,
    val sizeRange: SizeFilterRange,
    val fileType: VaultFileType,
    val sortMode: VaultSort
)

private data class VaultComputedResult(
    val items: List<DownloadWithTags> = emptyList(),
    val tagCounts: Map<Long, Int> = emptyMap()
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CustomThumbnailPickerSheet(
    item: DownloadEntity,
    app: RonnyBrowserApp,
    scrimColor: Color,
    onDismiss: () -> Unit,
    onSaved: () -> Unit
) {
    val ext = LocalRonnyColors.current
    val haptics = LocalRonnyHaptics.current
    val scope = rememberCoroutineScope()

    var durationMs by remember(item.id) { mutableLongStateOf(item.durationMs) }
    var selectedTimeMs by remember(item.id) { mutableLongStateOf((item.durationMs / 4L).coerceAtLeast(0L)) }
    var sliderFraction by remember(item.id) { mutableFloatStateOf(if (item.durationMs > 0L) 0.25f else 0f) }
    var previewBitmap by remember(item.id) { mutableStateOf<Bitmap?>(null) }
    var loadingFrame by remember { mutableStateOf(true) }
    var saving by remember { mutableStateOf(false) }

    LaunchedEffect(item.id) {
        if (durationMs <= 0L) {
            durationMs = app.vaultStorage.extractDurationMs(File(item.localPath))
            if (durationMs > 0L) {
                selectedTimeMs = (durationMs * sliderFraction).toLong()
            }
        }
    }

    LaunchedEffect(item.id, selectedTimeMs) {
        loadingFrame = true
        delay(120L)
        val bmp = app.vaultStorage.extractFrameAtTime(item.localPath, selectedTimeMs, maxWidth = 640)
        previewBitmap = bmp
        loadingFrame = false
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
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
            Text(
                "Set Custom Thumbnail",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                item.title,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(14.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color(0xFF0A0C12))
                    .border(1.dp, ext.borderSubtle, RoundedCornerShape(16.dp)),
                contentAlignment = Alignment.Center
            ) {
                val bmp = previewBitmap
                if (bmp != null && !bmp.isRecycled) {
                    Image(
                        bitmap = bmp.asImageBitmap(),
                        contentDescription = "Selected video frame",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else if (!loadingFrame) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(Icons.Rounded.Image, null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(36.dp))
                        Spacer(Modifier.height(6.dp))
                        Text(
                            "Could not decode frame at this timestamp",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                if (loadingFrame) {
                    CircularProgressIndicator(
                        color = ext.accentPrimary,
                        strokeWidth = 2.4.dp,
                        modifier = Modifier.size(28.dp)
                    )
                }
                Text(
                    "${FormatUtils.formatDuration(selectedTimeMs)} / ${FormatUtils.formatDuration(durationMs)}",
                    color = Color(0xFFF8FAFC),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(10.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(0xBF000000))
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }

            Spacer(Modifier.height(12.dp))
            Slider(
                value = sliderFraction,
                enabled = durationMs > 0L,
                onValueChange = { frac ->
                    sliderFraction = frac
                    selectedTimeMs = (frac * durationMs).toLong()
                },
                onValueChangeFinished = { haptics.tick() },
                colors = SliderDefaults.colors(
                    thumbColor = ext.accentPrimary,
                    activeTrackColor = ext.accentPrimary
                ),
                modifier = Modifier.fillMaxWidth()
            )
            Text(
                "Scrub to pick any exact frame. Stored privately inside Vault (.thumbs/.nomedia).",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(Modifier.height(16.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f).height(48.dp)
                ) {
                    Text("Cancel")
                }
                Button(
                    enabled = !saving && previewBitmap != null,
                    onClick = {
                        saving = true
                        scope.launch {
                            val savedPath = app.vaultStorage.saveCustomThumbnail(
                                downloadId = item.id,
                                mediaPath = item.localPath,
                                timeMs = selectedTimeMs,
                                previousThumbPath = item.thumbnailPath
                            )
                            if (savedPath != null) {
                                withContext(Dispatchers.IO) {
                                    app.database.downloadDao().updateThumbnail(item.id, savedPath)
                                }
                                onSaved()
                            } else {
                                saving = false
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ext.accentPrimary,
                        contentColor = ext.onAccentPrimary
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1.4f).height(48.dp)
                ) {
                    if (saving) {
                        CircularProgressIndicator(
                            color = ext.onAccentPrimary,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(18.dp)
                        )
                    } else {
                        Text("Save Frame", fontWeight = FontWeight.Bold)
                    }
                }
            }
            Spacer(Modifier.height(18.dp))
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun VaultVideoCard(
    item: DownloadEntity,
    tags: List<TagEntity>,
    folderName: String,
    showThumbnails: Boolean,
    compactMatrix: Boolean = false,
    selected: Boolean,
    isNew: Boolean = false,
    accent: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onOpenSourcePage: () -> Unit,
    onShowInfo: () -> Unit,
    onAssignTags: () -> Unit,
    onRename: () -> Unit,
    onSetCustomThumbnail: () -> Unit,
    onMove: () -> Unit,
    onExportPublic: () -> Unit,
    onDelete: () -> Unit
) {
    val context = LocalContext.current
    val haptics = LocalRonnyHaptics.current
    var menuOpen by remember { mutableStateOf(false) }
    val isAudio = item.mimeType.startsWith("audio/")
    val badgeInk = Color(0xFFF8FAFC)
    val cardShape = RoundedCornerShape(16.dp)
    val srcPageUrl = item.effectiveSourcePageUrl
    val dlUrl = item.effectiveDownloadUrl

    Column(
        modifier = modifier
            .fillMaxWidth()
            .ronnyPressScale(0.96f)
            .clip(cardShape)
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .then(
                if (selected) Modifier.border(2.dp, accent, cardShape)
                else Modifier.ronnySpecularBorder(cardShape, width = 0.75.dp)
            )
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(if (compactMatrix) 1f else 16f / 10f)
                .background(
                    if (showThumbnails) Color(0xFF0A0C12)
                    else MaterialTheme.colorScheme.surfaceContainerHigh
                ),
            contentAlignment = Alignment.Center
        ) {
            val thumb = item.thumbnailPath?.let { File(it) }
            if (showThumbnails && thumb != null && thumb.exists()) {
                AsyncImage(
                    model = thumb,
                    contentDescription = item.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                if (!compactMatrix) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Brush.verticalGradient(listOf(Color.Transparent, Color(0x99000000))))
                    )
                }
            } else {
                // Discreet monochrome file placeholder (thumbnails hidden by default)
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        if (isAudio) Icons.Rounded.Audiotrack else RonnyIcons.Video,
                        null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f),
                        modifier = Modifier.size(if (compactMatrix) 20.dp else 32.dp)
                    )
                    if (!compactMatrix && !showThumbnails && !isAudio) {
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "Preview hidden",
                            fontSize = 9.5.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.58f)
                        )
                    }
                }
            }
            if (!compactMatrix) {
                Row(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(6.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (isNew) {
                        val onAcc = remember(accent) { contrastInkFor(accent) }
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(accent)
                                .padding(horizontal = 5.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(
                                painter = painterResource(id = R.drawable.ic_ronny_r_button),
                                contentDescription = null,
                                tint = onAcc,
                                modifier = Modifier.size(10.dp)
                            )
                            Text(
                                "New",
                                fontSize = 9.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = onAcc
                            )
                        }
                    }
                    Text(
                        item.extension.uppercase(),
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (showThumbnails) badgeInk else MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(
                                if (showThumbnails) Color(0xB3000000)
                                else MaterialTheme.colorScheme.surfaceContainer
                            )
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            } else if (isNew && !selected) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(3.dp)
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(accent)
                )
            }
            if (selected) {
                Icon(
                    RonnyIcons.CheckCircle,
                    "Selected",
                    tint = accent,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(if (compactMatrix) 3.dp else 6.dp)
                        .size(if (compactMatrix) 16.dp else 22.dp)
                        .clip(CircleShape)
                        .background(Color(0xCC060B14))
                )
            }
            if (!compactMatrix && item.durationMs > 0L) {
                Text(
                    FormatUtils.formatDuration(item.durationMs),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (showThumbnails) badgeInk else MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(6.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(
                            if (showThumbnails) Color(0xB3000000)
                            else MaterialTheme.colorScheme.surfaceContainer
                        )
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                )
            }
        }

        if (!compactMatrix) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 10.dp, end = 2.dp, top = 8.dp, bottom = 8.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            item.title,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            "${FormatUtils.formatBytes(item.totalBytes)} • $folderName",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Box {
                        IconButton(onClick = { menuOpen = true }, modifier = Modifier.size(30.dp)) {
                            Icon(Icons.Rounded.MoreVert, "More", tint = MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(18.dp))
                        }
                        DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                            DropdownMenuItem(
                                text = { Text("Play") },
                                leadingIcon = { Icon(RonnyIcons.Play, null, modifier = Modifier.size(18.dp)) },
                                onClick = { menuOpen = false; onClick() }
                            )
                            if (!srcPageUrl.isNullOrBlank()) {
                                DropdownMenuItem(
                                    text = { Text("Open Source Page") },
                                    leadingIcon = { Icon(RonnyIcons.Share, null, modifier = Modifier.size(18.dp)) },
                                    onClick = { menuOpen = false; onOpenSourcePage() }
                                )
                            }
                            if (!dlUrl.isNullOrBlank()) {
                                DropdownMenuItem(
                                    text = { Text("Copy Download Link") },
                                    leadingIcon = { Icon(RonnyIcons.Copy, null, modifier = Modifier.size(18.dp)) },
                                    onClick = {
                                        menuOpen = false
                                        copyToClipboard(context, "Download Link", dlUrl)
                                        haptics.confirm()
                                        RonnyStatusPillController.show(
                                            message = "Download link copied",
                                            icon = RonnyIcons.Copy,
                                            tone = StatusPillTone.ACCENT
                                        )
                                    }
                                )
                            }
                            if (!srcPageUrl.isNullOrBlank()) {
                                DropdownMenuItem(
                                    text = { Text("Copy Source Page Link") },
                                    leadingIcon = { Icon(RonnyIcons.Copy, null, modifier = Modifier.size(18.dp)) },
                                    onClick = {
                                        menuOpen = false
                                        copyToClipboard(context, "Source Page Link", srcPageUrl)
                                        haptics.confirm()
                                        RonnyStatusPillController.show(
                                            message = "Source page link copied",
                                            icon = RonnyIcons.Copy,
                                            tone = StatusPillTone.ACCENT
                                        )
                                    }
                                )
                            }
                            DropdownMenuItem(
                                text = { Text("File Info / Details") },
                                leadingIcon = { Icon(RonnyIcons.Info, null, modifier = Modifier.size(18.dp)) },
                                onClick = { menuOpen = false; onShowInfo() }
                            )
                            DropdownMenuItem(
                                text = { Text("Assign Tags") },
                                leadingIcon = { Icon(RonnyIcons.Tag, null, modifier = Modifier.size(18.dp)) },
                                onClick = { menuOpen = false; onAssignTags() }
                            )
                            if (!isAudio) {
                                DropdownMenuItem(
                                    text = { Text("Set Custom Thumbnail") },
                                    leadingIcon = { Icon(Icons.Rounded.Image, null, modifier = Modifier.size(18.dp)) },
                                    onClick = { menuOpen = false; onSetCustomThumbnail() }
                                )
                            }
                            DropdownMenuItem(
                                text = { Text("Rename") },
                                leadingIcon = { Icon(Icons.Rounded.Edit, null, modifier = Modifier.size(18.dp)) },
                                onClick = { menuOpen = false; onRename() }
                            )
                            DropdownMenuItem(
                                text = { Text("Move to Folder") },
                                leadingIcon = { Icon(RonnyIcons.Folder, null, modifier = Modifier.size(18.dp)) },
                                onClick = { menuOpen = false; onMove() }
                            )
                            DropdownMenuItem(
                                text = { Text("Export to Device Downloads") },
                                leadingIcon = { Icon(RonnyIcons.Upload, null, modifier = Modifier.size(18.dp)) },
                                onClick = { menuOpen = false; onExportPublic() }
                            )
                            DropdownMenuItem(
                                text = { Text("Delete", color = MaterialTheme.colorScheme.error) },
                                leadingIcon = { Icon(RonnyIcons.Trash, null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp)) },
                                onClick = { menuOpen = false; onDelete() }
                            )
                        }
                    }
                }
                if (tags.isNotEmpty()) {
                    Spacer(Modifier.height(5.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(end = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        tags.take(2).forEach { tag ->
                            VaultTagPill(
                                tag = tag,
                                fallbackAccent = accent,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                        }
                        if (tags.size > 2) {
                            Text(
                                "+${tags.size - 2}",
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = accent,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(accent.copy(alpha = 0.14f))
                                    .padding(horizontal = 5.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QueueDownloadRow(
    item: DownloadEntity,
    activeThreads: Int,
    accent: Color,
    modifier: Modifier = Modifier,
    onInspect: () -> Unit,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onCancel: () -> Unit
) {
    val status = item.downloadStatus
    val pct = (item.progress * 100f).toInt().coerceIn(0, 100)
    val eta = if (status == DownloadStatus.DOWNLOADING && item.totalBytes > item.downloadedBytes) {
        FormatUtils.formatEta(item.totalBytes - item.downloadedBytes, item.speedBytesPerSec)
    } else ""
    val cardShape = RoundedCornerShape(16.dp)
    val tnumStyle = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum")

    Column(
        modifier = modifier
            .fillMaxWidth()
            .animateContentSize(RonnyMotion.weightedIntSize())
            .clip(cardShape)
            .background(
                if (status == DownloadStatus.FAILED) MaterialTheme.colorScheme.error.copy(alpha = 0.08f)
                else MaterialTheme.colorScheme.surfaceContainer
            )
            .then(
                if (status == DownloadStatus.FAILED) {
                    Modifier.border(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.35f), cardShape)
                } else {
                    Modifier.ronnySpecularBorder(cardShape, width = 0.75.dp, accentGlow = accent.copy(alpha = 0.22f))
                }
            )
            .clickable(onClick = onInspect)
            .padding(14.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (status != DownloadStatus.FAILED) {
                DownloadPieProgress(
                    progress = item.progress,
                    accentColor = accent,
                    size = 38.dp,
                    trackAlpha = 0.18f,
                    fillAlpha = 0.90f
                ) {
                    RollingNumberText(
                        text = "$pct%",
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = if (pct >= 55) contrastInkFor(accent) else MaterialTheme.colorScheme.onSurface
                    )
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        item.title,
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (status == DownloadStatus.DOWNLOADING && activeThreads > 0) {
                        val badgeLabel = if (activeThreads == 1) "1 stream" else "$activeThreads threads"
                        Text(
                            badgeLabel,
                            style = tnumStyle,
                            fontWeight = FontWeight.Bold,
                            color = accent,
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(accent.copy(alpha = 0.16f))
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
                when (status) {
                    DownloadStatus.DOWNLOADING -> {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            RollingNumberText(
                                text = FormatUtils.formatSpeed(item.speedBytesPerSec),
                                style = tnumStyle,
                                color = accent,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text("•", style = tnumStyle, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            RollingNumberText(
                                text = "$pct%",
                                style = tnumStyle,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontWeight = FontWeight.SemiBold
                            )
                            if (eta.isNotBlank()) {
                                Text("• $eta", style = tnumStyle, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                    DownloadStatus.PAUSED -> {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text("Paused •", style = tnumStyle, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            RollingNumberText(
                                text = "$pct%",
                                style = tnumStyle,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                    else -> {
                        val statusText = when (status) {
                            DownloadStatus.QUEUED -> "Queued..."
                            DownloadStatus.MERGING -> "Assembling into Private Vault..."
                            DownloadStatus.FAILED -> item.errorMessage?.takeIf { it.isNotBlank() } ?: "Download failed"
                            else -> status.name
                        }
                        Text(
                            statusText,
                            style = tnumStyle,
                            color = if (status == DownloadStatus.FAILED) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
            IconButton(onClick = onInspect, modifier = Modifier.size(32.dp)) {
                Icon(RonnyIcons.Info, "Inspect download", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
            }
            if (status == DownloadStatus.DOWNLOADING || status == DownloadStatus.QUEUED) {
                IconButton(onClick = onPause, modifier = Modifier.size(32.dp)) {
                    Icon(RonnyIcons.Pause, "Pause", tint = accent, modifier = Modifier.size(18.dp))
                }
            } else if (status == DownloadStatus.PAUSED) {
                IconButton(onClick = onResume, modifier = Modifier.size(32.dp)) {
                    Icon(RonnyIcons.Play, "Resume", tint = accent, modifier = Modifier.size(18.dp))
                }
            }
            if (status != DownloadStatus.FAILED) {
                IconButton(onClick = onCancel, modifier = Modifier.size(32.dp)) {
                    Icon(RonnyIcons.Close, "Cancel", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(17.dp))
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        LinearProgressIndicator(
            progress = { item.progress.coerceIn(0f, 1f) },
            color = if (status == DownloadStatus.FAILED) MaterialTheme.colorScheme.error else accent,
            trackColor = if (status == DownloadStatus.FAILED) MaterialTheme.colorScheme.error.copy(alpha = 0.18f) else accent.copy(alpha = 0.16f),
            modifier = Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(3.dp))
        )
        Spacer(Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                "${FormatUtils.formatBytes(item.downloadedBytes)} / ${if (item.totalBytes > 0) FormatUtils.formatBytes(item.totalBytes) else "Unknown"}",
                style = tnumStyle,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (status == DownloadStatus.FAILED) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(
                        onClick = onResume,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                        modifier = Modifier.height(28.dp)
                    ) {
                        Icon(RonnyIcons.RotateCw, null, tint = accent, modifier = Modifier.size(13.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Retry", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = accent)
                    }
                    TextButton(
                        onClick = onCancel,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                        modifier = Modifier.height(28.dp)
                    ) {
                        Icon(RonnyIcons.Trash, null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(13.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Delete", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.error)
                    }
                }
            } else if (item.qualityLabel.isNotBlank()) {
                Text(item.qualityLabel, style = tnumStyle, color = accent, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
private fun EmptyStateBox(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String
) {
    Box(modifier = Modifier.fillMaxSize().padding(32.dp), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(icon, null, tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f), modifier = Modifier.size(52.dp))
            Spacer(Modifier.height(12.dp))
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onBackground)
            Spacer(Modifier.height(6.dp))
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun FolderNameDialog(
    title: String,
    initialName: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var text by remember { mutableStateOf(initialName) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            OutlinedTextField(
                value = text,
                onValueChange = { text = it },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            )
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
        confirmButton = {
            TextButton(enabled = text.isNotBlank(), onClick = { onConfirm(text.trim()) }) {
                Text("Save", fontWeight = FontWeight.Bold)
            }
        }
    )
}
