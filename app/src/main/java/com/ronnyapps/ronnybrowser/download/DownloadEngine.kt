package com.ronnyapps.ronnybrowser.download

import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat
import com.ronnyapps.ronnybrowser.core.SmartUrlUtils
import com.ronnyapps.ronnybrowser.data.local.DownloadChunkDao
import com.ronnyapps.ronnybrowser.data.local.DownloadChunkEntity
import com.ronnyapps.ronnybrowser.data.local.DownloadDao
import com.ronnyapps.ronnybrowser.data.local.DownloadEntity
import com.ronnyapps.ronnybrowser.data.local.DownloadStatus
import com.ronnyapps.ronnybrowser.data.local.VideoMarkerDao
import com.ronnyapps.ronnybrowser.data.repository.SettingsRepository
import com.ronnyapps.ronnybrowser.media.DetectedMedia
import com.ronnyapps.ronnybrowser.media.HlsParser
import com.ronnyapps.ronnybrowser.media.MediaHttpClient
import com.ronnyapps.ronnybrowser.media.MediaKind
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import okhttp3.Request
import org.json.JSONObject
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.RandomAccessFile
import java.math.BigInteger
import java.nio.ByteBuffer
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicLong
import javax.crypto.Cipher
import javax.crypto.spec.IvParameterSpec
import javax.crypto.spec.SecretKeySpec

data class AggregateDownloadProgress(
    val activeCount: Int = 0,
    val averageProgress: Float = 0f,
    val totalSpeedBytesPerSec: Long = 0L
)

class DownloadEngine(
    private val context: Context,
    private val downloadDao: DownloadDao,
    private val downloadChunkDao: DownloadChunkDao? = null,
    val vaultStorage: VaultStorage,
    private val settingsRepository: SettingsRepository,
    private val videoMarkerDao: VideoMarkerDao? = null,
    private val tagDao: com.ronnyapps.ronnybrowser.data.local.TagDao? = null,
    private val ledgerDao: com.ronnyapps.ronnybrowser.data.local.DownloadSourceLedgerDao? = null
) {
    companion object {
        private const val IO_BUFFER_SIZE = 64 * 1024 // 64 KB high-throughput buffer
        private const val MULTI_THREAD_MIN_BYTES = 1L * 1024L * 1024L // > 1 MB
        private const val MIN_INITIAL_CHUNK_BYTES = 256L * 1024L // 256 KB
        private const val MIN_WORK_STEAL_REMAINING = 512L * 1024L // split when >= 512 KB left
        private const val MAX_CHUNK_RETRIES = 4
        private const val HLS_MEMORY_WINDOW = 16
        private const val HLS_MEMORY_MAX_BYTES = 16L * 1024L * 1024L
        private const val PROGRESS_EMIT_INTERVAL_MS = 350L
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val activeJobs = ConcurrentHashMap<String, Job>()
    private val pauseFlags = ConcurrentHashMap<String, AtomicBoolean>()
    private val cancelFlags = ConcurrentHashMap<String, AtomicBoolean>()
    private val keyCache = ConcurrentHashMap<String, ByteArray>()

    @Volatile
    private var maxConcurrent = 3

    @Volatile
    private var parallelEnabled = true

    @Volatile
    private var multiThreadedEnabled = true

    @Volatile
    private var configuredThreadCount = 8

    private val pendingEnqueueCount = AtomicInteger(0)

    private val _pendingImmediate = MutableStateFlow<Map<String, DownloadEntity>>(emptyMap())
    val pendingImmediate: StateFlow<Map<String, DownloadEntity>> = _pendingImmediate.asStateFlow()

    private val _recentlyCompletedIds = MutableStateFlow<Set<String>>(emptySet())
    val recentlyCompletedIds: StateFlow<Set<String>> = _recentlyCompletedIds.asStateFlow()

    fun markNewBadgeSeen(id: String) {
        _recentlyCompletedIds.update { if (id in it) it - id else it }
    }

    fun hasPendingEnqueues(): Boolean = pendingEnqueueCount.get() > 0 || _pendingImmediate.value.isNotEmpty()

    private val _aggregateProgress = MutableStateFlow(AggregateDownloadProgress())
    val aggregateProgress: StateFlow<AggregateDownloadProgress> = _aggregateProgress.asStateFlow()

    private val _activeThreadsById = MutableStateFlow<Map<String, Int>>(emptyMap())
    val activeThreadsById: StateFlow<Map<String, Int>> = _activeThreadsById.asStateFlow()

    val allDownloads: StateFlow<List<DownloadEntity>> = downloadDao.observeAll()
        .stateIn(scope, SharingStarted.Eagerly, emptyList())

    val completedDownloads: StateFlow<List<DownloadEntity>> = downloadDao.observeCompleted()
        .stateIn(scope, SharingStarted.Eagerly, emptyList())

    val queuedDownloads: StateFlow<List<DownloadEntity>> = downloadDao.observeQueue()
        .stateIn(scope, SharingStarted.Eagerly, emptyList())

    val activeDownloadCount: StateFlow<Int> = allDownloads
        .map { list ->
            list.count {
                it.downloadStatus == DownloadStatus.DOWNLOADING ||
                    it.downloadStatus == DownloadStatus.QUEUED ||
                    it.downloadStatus == DownloadStatus.MERGING
            }
        }
        .stateIn(scope, SharingStarted.Eagerly, 0)

    init {
        vaultStorage.ensureInitialized()
        scope.launch {
            settingsRepository.settingsFlow.collect { s ->
                val prevMax = maxConcurrent
                parallelEnabled = s.parallelDownloadingEnabled
                multiThreadedEnabled = s.multiThreadedDownloadingEnabled
                maxConcurrent = if (s.parallelDownloadingEnabled) s.maxConcurrentDownloads.coerceIn(1, 5) else 1
                configuredThreadCount = if (s.multiThreadedDownloadingEnabled) s.downloadThreadCount.coerceIn(4, 8) else 1
                if (maxConcurrent > prevMax) {
                    scheduleNext()
                }
            }
        }
        scope.launch {
            // Mark orphaned downloading tasks from abrupt app kill as paused so users can resume
            val orphaned = downloadDao.getInProgress()
            orphaned.forEach { entity ->
                if (!activeJobs.containsKey(entity.id) && !_pendingImmediate.value.containsKey(entity.id)) {
                    downloadDao.updateProgress(
                        id = entity.id,
                        status = DownloadStatus.PAUSED.name,
                        progress = entity.progress,
                        downloadedBytes = entity.downloadedBytes,
                        totalBytes = entity.totalBytes,
                        speed = 0L
                    )
                }
            }
        }
        scope.launch {
            allDownloads.collect { list ->
                // Prune any frame-1 pending items that Room has now emitted
                if (_pendingImmediate.value.isNotEmpty() && list.isNotEmpty()) {
                    val roomIds = list.map { it.id }.toSet()
                    _pendingImmediate.update { map ->
                        map.filterKeys { it !in roomIds }
                    }
                }
                val active = list.filter {
                    it.downloadStatus == DownloadStatus.DOWNLOADING ||
                        it.downloadStatus == DownloadStatus.MERGING ||
                        it.downloadStatus == DownloadStatus.QUEUED
                }
                if (active.isEmpty() && _pendingImmediate.value.isEmpty()) {
                    _aggregateProgress.value = AggregateDownloadProgress()
                } else {
                    val pendingList = _pendingImmediate.value.values.filter { p -> active.none { it.id == p.id } }
                    val combinedActive = active + pendingList
                    val avg = combinedActive.map { it.progress.coerceIn(0f, 1f) }.average().toFloat()
                    val spd = combinedActive.sumOf { it.speedBytesPerSec }
                    _aggregateProgress.value = AggregateDownloadProgress(
                        activeCount = combinedActive.size,
                        averageProgress = avg,
                        totalSpeedBytesPerSec = spd
                    )
                }
            }
        }
    }

    private fun setActiveThreads(id: String, count: Int) {
        _activeThreadsById.update { current ->
            if (count <= 0) {
                if (current.containsKey(id)) current - id else current
            } else {
                if (current[id] == count) current else current + (id to count)
            }
        }
    }

    fun enqueue(
        media: DetectedMedia,
        overrideUrl: String = media.url,
        customTitle: String = media.title,
        qualityLabel: String = "",
        folderId: Long? = null,
        estimatedSizeBytes: Long = media.contentLengthBytes,
        durationMs: Long = media.durationMs,
        initialTagIds: Set<Long> = emptySet()
    ): String {
        val id = UUID.randomUUID().toString()
        val cleanUrl = overrideUrl.trim()
        val isHls = media.kind == MediaKind.HLS || cleanUrl.lowercase().contains(".m3u8")
        val isDash = media.kind == MediaKind.DASH || cleanUrl.lowercase().contains(".mpd")
        val ext = when {
            isHls -> "ts"
            media.isAudio -> media.extension.ifBlank { "mp3" }
            else -> media.extension.ifBlank { "mp4" }
        }
        val cleanTitle = SmartUrlUtils.sanitizeFileName(customTitle, "Video")
        val fileName = "$cleanTitle.$ext"

        val headersMap = media.headers
        val capturedPage = media.pageUrl.ifBlank {
            headersMap["Referer"] ?: headersMap["referer"] ?: ""
        }
        val initialStatus = if (activeJobs.count { it.value.isActive } < maxConcurrent) {
            DownloadStatus.DOWNLOADING.name
        } else {
            DownloadStatus.QUEUED.name
        }
        val now = System.currentTimeMillis()
        val entity = DownloadEntity(
            id = id,
            title = cleanTitle,
            fileName = fileName,
            sourceUrl = cleanUrl,
            pageUrl = capturedPage,
            sourcePageUrl = capturedPage.ifBlank { null },
            downloadUrl = cleanUrl,
            headersJson = media.headersToJson(),
            mimeType = if (isHls) "video/mp2t" else media.mimeType,
            extension = ext,
            isHls = isHls,
            isDash = isDash,
            qualityLabel = qualityLabel,
            folderId = folderId,
            status = initialStatus,
            totalBytes = estimatedSizeBytes.coerceAtLeast(0L),
            durationMs = durationMs,
            createdAt = now,
            updatedAt = now
        )

        // Frame-1 visibility before Room emits asynchronously
        pendingEnqueueCount.incrementAndGet()
        _pendingImmediate.update { it + (id to entity) }
        _aggregateProgress.update { prev ->
            prev.copy(activeCount = prev.activeCount + 1)
        }

        scope.launch {
            try {
                // Always persist into Room DB BEFORE dispatching to DownloadForegroundService
                downloadDao.upsert(entity)
                if (initialTagIds.isNotEmpty()) {
                    tagDao?.applyBulkTagChanges(listOf(id), initialTagIds, emptySet())
                }
                startDownloadService()
                scheduleNext()
            } catch (e: Exception) {
                android.util.Log.e("RonnyDownload", "Failed to enqueue download id=$id url=$cleanUrl", e)
                val reason = e.message?.takeIf { it.isNotBlank() } ?: e::class.simpleName ?: "Could not start download"
                val failed = entity.copy(status = DownloadStatus.FAILED.name, errorMessage = reason, speedBytesPerSec = 0L)
                _pendingImmediate.update { it - id }
                runCatching { downloadDao.upsert(failed) }
                com.ronnyapps.ronnybrowser.ui.components.RonnyStatusPillController.show(
                    message = "Download failed: $reason",
                    icon = com.ronnyapps.ronnybrowser.ui.icons.RonnyIcons.Close,
                    tone = com.ronnyapps.ronnybrowser.ui.components.StatusPillTone.ERROR
                )
            } finally {
                pendingEnqueueCount.decrementAndGet()
            }
        }
        return id
    }

    fun pause(id: String) {
        pauseFlags[id]?.set(true)
        activeJobs[id]?.cancel()
        setActiveThreads(id, 0)
        scope.launch {
            val current = downloadDao.getById(id) ?: return@launch
            downloadDao.updateProgress(
                id = id,
                status = DownloadStatus.PAUSED.name,
                progress = current.progress,
                downloadedBytes = current.downloadedBytes,
                totalBytes = current.totalBytes,
                speed = 0L
            )
            scheduleNext()
        }
    }

    fun pauseAll() {
        val ids = activeJobs.keys.toList()
        ids.forEach { pause(it) }
    }

    fun resume(id: String) {
        pauseFlags[id]?.set(false)
        cancelFlags[id]?.set(false)
        pendingEnqueueCount.incrementAndGet()
        scope.launch {
            try {
                val current = downloadDao.getById(id) ?: return@launch
                val nextStatus = if (activeJobs.count { it.value.isActive } < maxConcurrent) {
                    DownloadStatus.DOWNLOADING.name
                } else {
                    DownloadStatus.QUEUED.name
                }
                downloadDao.updateProgress(
                    id = id,
                    status = nextStatus,
                    progress = current.progress,
                    downloadedBytes = current.downloadedBytes,
                    totalBytes = current.totalBytes,
                    speed = 0L,
                    error = null
                )
                startDownloadService()
                scheduleNext()
            } catch (e: Exception) {
                android.util.Log.e("RonnyDownload", "Resume/Retry failed id=$id", e)
            } finally {
                pendingEnqueueCount.decrementAndGet()
            }
        }
    }

    fun cancel(id: String) {
        cancelFlags[id]?.set(true)
        activeJobs[id]?.cancel()
        setActiveThreads(id, 0)
        _pendingImmediate.update { it - id }
        _recentlyCompletedIds.update { it - id }
        scope.launch {
            val current = downloadDao.getById(id)
            if (current != null) {
                vaultStorage.deleteFileAndThumb(current.localPath, current.thumbnailPath)
            }
            vaultStorage.cleanupTemp(id)
            downloadChunkDao?.deleteForDownload(id)
            downloadDao.deleteById(id)
            pauseFlags.remove(id)
            cancelFlags.remove(id)
            activeJobs.remove(id)
            scheduleNext()
        }
    }

    fun deleteVaultItems(ids: List<String>) {
        _pendingImmediate.update { map -> map.filterKeys { it !in ids } }
        _recentlyCompletedIds.update { it - ids.toSet() }
        scope.launch {
            ids.forEach { id ->
                val item = downloadDao.getById(id)
                if (item != null) {
                    vaultStorage.deleteFileAndThumb(item.localPath, item.thumbnailPath)
                }
                vaultStorage.cleanupTemp(id)
                setActiveThreads(id, 0)
            }
            downloadChunkDao?.deleteForDownloads(ids)
            downloadDao.deleteByIds(ids)
            videoMarkerDao?.deleteForVideos(ids)
        }
    }

    fun hasActiveJobs(): Boolean = activeJobs.isNotEmpty()

    private fun startDownloadService() {
        try {
            val intent = Intent(context, DownloadForegroundService::class.java).apply {
                action = DownloadForegroundService.ACTION_START_QUEUE
            }
            ContextCompat.startForegroundService(context, intent)
        } catch (e: Exception) {
            // Log explicitly; DownloadEngine's own IO scope still executes the download immediately
            android.util.Log.e("RonnyDownload", "startForegroundService failed; continuing in-process", e)
        }
    }

    internal suspend fun scheduleNext() {
        val runningCount = activeJobs.count { it.value.isActive }
        val slots = (maxConcurrent - runningCount).coerceAtLeast(0)
        if (slots == 0) return

        val all = downloadDao.getInProgress()
        val ready = all
            .filter {
                (it.downloadStatus == DownloadStatus.QUEUED || it.downloadStatus == DownloadStatus.DOWNLOADING) &&
                    !activeJobs.containsKey(it.id)
            }
            .sortedBy { it.createdAt }
            .take(slots)

        ready.forEach { entity ->
            launchDownloadJob(entity)
        }
    }

    private fun launchDownloadJob(entity: DownloadEntity) {
        if (activeJobs.containsKey(entity.id)) return
        val pauseFlag = AtomicBoolean(false)
        val cancelFlag = AtomicBoolean(false)
        pauseFlags[entity.id] = pauseFlag
        cancelFlags[entity.id] = cancelFlag

        val job = scope.launch {
            try {
                if (entity.isDash) {
                    throw IllegalStateException("DASH offline muxing is not supported for this manifest. Play directly in Ronny Player.")
                }
                val u = entity.sourceUrl.trim()
                if (!u.startsWith("http://", ignoreCase = true) && !u.startsWith("https://", ignoreCase = true)) {
                    throw IllegalArgumentException("Unsupported download URL scheme: ${u.take(48)}")
                }
                if (entity.isHls) {
                    runHlsDownload(entity, pauseFlag, cancelFlag)
                } else {
                    runDirectDownload(entity, pauseFlag, cancelFlag)
                }
            } catch (_: CancellationException) {
                if (cancelFlag.get()) {
                    vaultStorage.cleanupTemp(entity.id)
                    downloadChunkDao?.deleteForDownload(entity.id)
                } else {
                    val cur = downloadDao.getById(entity.id)
                    if (cur != null && cur.downloadStatus != DownloadStatus.COMPLETED) {
                        downloadDao.updateProgress(
                            id = entity.id,
                            status = DownloadStatus.PAUSED.name,
                            progress = cur.progress,
                            downloadedBytes = cur.downloadedBytes,
                            totalBytes = cur.totalBytes,
                            speed = 0L
                        )
                    }
                }
            } catch (e: Exception) {
                android.util.Log.e("RonnyDownload", "Download failed id=${entity.id} url=${entity.sourceUrl}", e)
                if (!pauseFlag.get() && !cancelFlag.get()) {
                    val cur = downloadDao.getById(entity.id)
                    val reason = e.message?.takeIf { it.isNotBlank() }
                        ?: "${e::class.simpleName ?: "Error"}: Download failed"
                    downloadDao.updateProgress(
                        id = entity.id,
                        status = DownloadStatus.FAILED.name,
                        progress = cur?.progress ?: 0f,
                        downloadedBytes = cur?.downloadedBytes ?: 0L,
                        totalBytes = cur?.totalBytes ?: 0L,
                        speed = 0L,
                        error = reason
                    )
                }
            } finally {
                setActiveThreads(entity.id, 0)
                activeJobs.remove(entity.id)
                pauseFlags.remove(entity.id)
                cancelFlags.remove(entity.id)
                scheduleNext()
            }
        }
        activeJobs[entity.id] = job
    }

    // -------------------------------------------------------------------------
    // Direct HTTP: 8-Thread Zero-Copy FileChannel + Dynamic Work-Stealing
    // -------------------------------------------------------------------------

    private data class ProbeResult(val totalBytes: Long, val supportsRanges: Boolean)

    private fun probeRemoteFile(url: String, headers: Map<String, String>, fallbackTotal: Long): ProbeResult {
        var totalBytes = fallbackTotal
        var supportsRanges = false

        val rangeReq = Request.Builder()
            .url(url)
            .header("Range", "bytes=0-0")
            .apply { MediaHttpClient.applyHeaders(this, headers) }
            .build()

        var tryHead = false
        try {
            MediaHttpClient.downloadClient.newCall(rangeReq).execute().use { resp ->
                when {
                    resp.code == 206 -> {
                        supportsRanges = true
                        val cr = resp.header("Content-Range") // bytes 0-0/12345
                        val parsedTotal = cr?.substringAfter('/')?.trim()?.toLongOrNull()
                        if (parsedTotal != null && parsedTotal > 0L) {
                            totalBytes = parsedTotal
                        }
                    }
                    resp.code == 200 -> {
                        val cl = resp.header("Content-Length")?.toLongOrNull() ?: 0L
                        if (cl > 0L) totalBytes = cl
                        supportsRanges = resp.header("Accept-Ranges")?.equals("bytes", ignoreCase = true) == true
                    }
                    resp.code == 403 || resp.code == 405 || resp.code == 416 || resp.code == 501 -> {
                        tryHead = true
                    }
                }
            }
        } catch (_: Exception) {
            tryHead = true
        }

        if (tryHead) {
            try {
                val headReq = Request.Builder()
                    .url(url)
                    .head()
                    .apply { MediaHttpClient.applyHeaders(this, headers) }
                    .build()
                MediaHttpClient.downloadClient.newCall(headReq).execute().use { resp ->
                    if (resp.isSuccessful) {
                        val cl = resp.header("Content-Length")?.toLongOrNull() ?: 0L
                        if (cl > 0L) totalBytes = cl
                        supportsRanges = resp.header("Accept-Ranges")?.equals("bytes", ignoreCase = true) == true
                    }
                }
            } catch (_: Exception) {
                // Fall back silently to single-stream GET
            }
        }

        return ProbeResult(totalBytes = maxOf(0L, totalBytes), supportsRanges = supportsRanges)
    }

    private class MutableChunk(
        val chunkIndex: Int,
        val startByte: Long,
        var reservedByte: Long,
        var committedByte: Long,
        var endByte: Long,
        var assigned: Boolean = false,
        var completed: Boolean = false
    ) {
        fun toEntity(downloadId: String): DownloadChunkEntity = DownloadChunkEntity(
            downloadId = downloadId,
            chunkIndex = chunkIndex,
            startByte = startByte,
            currentByte = committedByte,
            endByte = endByte
        )
    }

    private suspend fun runDirectDownload(
        entity: DownloadEntity,
        pauseFlag: AtomicBoolean,
        cancelFlag: AtomicBoolean
    ) = withContext(Dispatchers.IO) {
        val headers = DetectedMedia.headersFromJson(entity.headersJson)
        val workDir = vaultStorage.tempWorkDir(entity.id)

        val probe = probeRemoteFile(entity.sourceUrl, headers, entity.totalBytes)
        val totalBytes = probe.totalBytes
        val supportsRanges = probe.supportsRanges

        val existingTarget = entity.localPath
            .takeIf { it.isNotBlank() }
            ?.let { File(it) }
            ?.takeIf { it.parentFile?.absolutePath == vaultStorage.vaultDir.absolutePath }
        val targetFile = existingTarget ?: vaultStorage.createTargetFile(entity.id, entity.title, entity.extension)

        downloadDao.updateTargetMeta(entity.id, targetFile.absolutePath, totalBytes)

        val requestedThreads = if (multiThreadedEnabled) configuredThreadCount.coerceIn(4, 8) else 1
        val useMultiThread = multiThreadedEnabled && supportsRanges && totalBytes > MULTI_THREAD_MIN_BYTES
        var singleSupportsRanges = supportsRanges

        if (useMultiThread) {
            val completedZeroCopy = try {
                runMultiThreadDirectDownload(
                    entity = entity,
                    targetFile = targetFile,
                    headers = headers,
                    totalBytes = totalBytes,
                    requestedThreads = requestedThreads,
                    pauseFlag = pauseFlag,
                    cancelFlag = cancelFlag
                )
            } catch (ce: CancellationException) {
                throw ce
            } catch (_: Exception) {
                // Server rejected parallel Range workers -> silently fall back to single-stream GET
                false
            }
            if (completedZeroCopy) {
                downloadChunkDao?.deleteForDownload(entity.id)
                finalizeDownload(entity, targetFile)
                return@withContext
            }
            // Server rejected Range mid-flight -> gracefully fall back to single stream
            downloadChunkDao?.deleteForDownload(entity.id)
            singleSupportsRanges = false
        }

        // Single high-buffer (64 KB) stream fallback with resume support
        runSingleStreamDownload(
            entity = entity,
            workDir = workDir,
            targetFile = targetFile,
            headers = headers,
            initialTotalBytes = totalBytes,
            supportsRanges = singleSupportsRanges,
            pauseFlag = pauseFlag,
            cancelFlag = cancelFlag
        )
        finalizeDownload(entity, targetFile)
    }

    /**
     * Returns true if download completed via multi-threaded zero-copy FileChannel,
     * or false if the server ignored Range requests (HTTP 200) and caller should fall back.
     */
    private suspend fun runMultiThreadDirectDownload(
        entity: DownloadEntity,
        targetFile: File,
        headers: Map<String, String>,
        totalBytes: Long,
        requestedThreads: Int,
        pauseFlag: AtomicBoolean,
        cancelFlag: AtomicBoolean
    ): Boolean {
        val initialWorkers = minOf(
            requestedThreads,
            maxOf(1, (totalBytes / MIN_INITIAL_CHUNK_BYTES).toInt())
        )
        val lock = Any()
        val chunks = mutableListOf<MutableChunk>()
        var nextChunkIndex = 0

        // Attempt lossless resume from persisted Room chunks
        val savedChunks = downloadChunkDao?.getForDownload(entity.id).orEmpty()
        val validResume = savedChunks.isNotEmpty() &&
            targetFile.exists() &&
            targetFile.length() == totalBytes &&
            entity.totalBytes == totalBytes &&
            isValidContiguousChunks(savedChunks, totalBytes)

        if (validResume) {
            savedChunks.sortedBy { it.startByte }.forEach { c ->
                val done = c.currentByte > c.endByte
                chunks.add(
                    MutableChunk(
                        chunkIndex = c.chunkIndex,
                        startByte = c.startByte,
                        reservedByte = c.currentByte,
                        committedByte = c.currentByte,
                        endByte = c.endByte,
                        assigned = false,
                        completed = done
                    )
                )
            }
            nextChunkIndex = (chunks.maxOfOrNull { it.chunkIndex } ?: -1) + 1
        } else {
            downloadChunkDao?.deleteForDownload(entity.id)
            // Pre-allocate exact final file inside Private Vault (zero post-download merge!)
            RandomAccessFile(targetFile, "rw").use { raf ->
                if (raf.length() != totalBytes) {
                    raf.setLength(totalBytes)
                }
            }
            val baseSize = totalBytes / initialWorkers
            var cursor = 0L
            for (i in 0 until initialWorkers) {
                val end = if (i == initialWorkers - 1) totalBytes - 1L else (cursor + baseSize - 1L)
                chunks.add(
                    MutableChunk(
                        chunkIndex = nextChunkIndex++,
                        startByte = cursor,
                        reservedByte = cursor,
                        committedByte = cursor,
                        endByte = end
                    )
                )
                cursor = end + 1L
            }
            downloadChunkDao?.upsertAll(chunks.map { it.toEntity(entity.id) })
        }

        val initialDownloaded = synchronized(lock) {
            chunks.sumOf { (it.committedByte - it.startByte).coerceAtLeast(0L) }
        }
        val totalDownloaded = AtomicLong(initialDownloaded)
        val lastEmitTime = AtomicLong(System.currentTimeMillis())
        val lastEmitBytes = AtomicLong(initialDownloaded)
        val emaSpeed = AtomicLong(0L)
        val fallbackToSingle = AtomicBoolean(false)
        val maxConcurrencyLimit = AtomicInteger(initialWorkers)
        val activeWorkerCount = AtomicInteger(0)

        fun snapshotEntities(): List<DownloadChunkEntity> = synchronized(lock) {
            chunks.map { it.toEntity(entity.id) }
        }

        suspend fun persistAndEmit(force: Boolean = false) {
            val now = System.currentTimeMillis()
            val prevTime = lastEmitTime.get()
            val elapsed = now - prevTime
            if (!force && elapsed < PROGRESS_EMIT_INTERVAL_MS) return
            if (!force && !lastEmitTime.compareAndSet(prevTime, now)) return
            if (force) lastEmitTime.set(now)

            val curBytes = totalDownloaded.get().coerceIn(0L, totalBytes)
            val prevBytes = lastEmitBytes.getAndSet(curBytes)
            val deltaBytes = (curBytes - prevBytes).coerceAtLeast(0L)
            if (elapsed > 0L) {
                val instSpeed = (deltaBytes * 1000L) / elapsed
                val prevSpd = emaSpeed.get()
                val smoothed = if (prevSpd == 0L) instSpeed else ((prevSpd * 3L + instSpeed) / 4L)
                emaSpeed.set(smoothed)
            }
            val progress = (curBytes.toFloat() / totalBytes.toFloat()).coerceIn(0f, 0.99f)
            downloadChunkDao?.upsertAll(snapshotEntities())
            downloadDao.updateProgress(
                id = entity.id,
                status = DownloadStatus.DOWNLOADING.name,
                progress = progress,
                downloadedBytes = curBytes,
                totalBytes = totalBytes,
                speed = emaSpeed.get()
            )
        }

        fun claimNextOrSteal(): Pair<MutableChunk, List<DownloadChunkEntity>?>? = synchronized(lock) {
            val pending = chunks.firstOrNull { !it.assigned && !it.completed && it.reservedByte <= it.endByte }
            if (pending != null) {
                pending.assigned = true
                return pending to null
            }

            // Dynamic IDM-style work-stealing: split largest remaining active chunk in half
            val victim = chunks
                .filter { !it.completed && it.reservedByte <= it.endByte }
                .maxByOrNull { it.endByte - it.reservedByte + 1L }
                ?: return null

            val remaining = victim.endByte - victim.reservedByte + 1L
            if (remaining < MIN_WORK_STEAL_REMAINING) return null

            val splitOffset = victim.reservedByte + (remaining / 2L)
            val oldEnd = victim.endByte
            victim.endByte = splitOffset - 1L

            val stolen = MutableChunk(
                chunkIndex = nextChunkIndex++,
                startByte = splitOffset,
                reservedByte = splitOffset,
                committedByte = splitOffset,
                endByte = oldEnd,
                assigned = true,
                completed = false
            )
            chunks.add(stolen)
            return stolen to listOf(victim.toEntity(entity.id), stolen.toEntity(entity.id))
        }

        downloadDao.updateProgress(
            id = entity.id,
            status = DownloadStatus.DOWNLOADING.name,
            progress = (initialDownloaded.toFloat() / totalBytes.toFloat()).coerceIn(0f, 0.99f),
            downloadedBytes = initialDownloaded,
            totalBytes = totalBytes,
            speed = 0L
        )
        setActiveThreads(entity.id, initialWorkers)

        var firstError: Exception? = null
        val fatalErrorFlag = AtomicBoolean(false)

        RandomAccessFile(targetFile, "rw").use { raf ->
            val channel = raf.channel
            coroutineScope {
                val workerJobs = (0 until initialWorkers).map {
                    async(Dispatchers.IO) {
                        var countedActive = false
                        try {
                            while (!pauseFlag.get() && !cancelFlag.get() && !fallbackToSingle.get() && !fatalErrorFlag.get()) {
                                if (countedActive && activeWorkerCount.get() > maxConcurrencyLimit.get()) {
                                    break
                                }
                                if (!countedActive) {
                                    val nowActive = activeWorkerCount.incrementAndGet()
                                    if (nowActive > maxConcurrencyLimit.get()) {
                                        activeWorkerCount.decrementAndGet()
                                        break
                                    }
                                    countedActive = true
                                    setActiveThreads(entity.id, nowActive)
                                }

                                val claimed = claimNextOrSteal() ?: break
                                val chunk = claimed.first
                                val dirtySplitEntities = claimed.second
                                if (dirtySplitEntities != null) {
                                    downloadChunkDao?.upsertAll(dirtySplitEntities)
                                }

                                try {
                                    downloadChunkWithRetry(
                                        entityId = entity.id,
                                        url = entity.sourceUrl,
                                        headers = headers,
                                        chunk = chunk,
                                        lock = lock,
                                        channel = channel,
                                        totalDownloaded = totalDownloaded,
                                        maxConcurrencyLimit = maxConcurrencyLimit,
                                        pauseFlag = pauseFlag,
                                        cancelFlag = cancelFlag,
                                        fallbackToSingle = fallbackToSingle,
                                        fatalErrorFlag = fatalErrorFlag,
                                        onProgressTick = { persistAndEmit(false) }
                                    )
                                } finally {
                                    synchronized(lock) {
                                        chunk.assigned = false
                                        if (chunk.committedByte > chunk.endByte) {
                                            chunk.completed = true
                                        }
                                    }
                                }
                            }
                        } catch (e: CancellationException) {
                            throw e
                        } catch (e: Exception) {
                            if (!pauseFlag.get() && !cancelFlag.get() && !fallbackToSingle.get()) {
                                if (fatalErrorFlag.compareAndSet(false, true)) {
                                    firstError = e
                                }
                            }
                        } finally {
                            if (countedActive) {
                                val remaining = activeWorkerCount.decrementAndGet().coerceAtLeast(0)
                                setActiveThreads(entity.id, remaining)
                            }
                        }
                    }
                }
                workerJobs.awaitAll()
            }
        }

        if (fallbackToSingle.get()) {
            return false
        }

        if (pauseFlag.get() || cancelFlag.get()) {
            if (!cancelFlag.get()) {
                persistAndEmit(true)
            }
            throw CancellationException("Paused or canceled")
        }

        firstError?.let {
            persistAndEmit(true)
            throw it
        }

        val allDone = synchronized(lock) {
            chunks.all { it.committedByte > it.endByte }
        }
        if (!allDone) {
            persistAndEmit(true)
            throw IllegalStateException("Incomplete multi-thread download; tap retry to resume.")
        }

        return true
    }

    private suspend fun downloadChunkWithRetry(
        entityId: String,
        url: String,
        headers: Map<String, String>,
        chunk: MutableChunk,
        lock: Any,
        channel: java.nio.channels.FileChannel,
        totalDownloaded: AtomicLong,
        maxConcurrencyLimit: AtomicInteger,
        pauseFlag: AtomicBoolean,
        cancelFlag: AtomicBoolean,
        fallbackToSingle: AtomicBoolean,
        fatalErrorFlag: AtomicBoolean,
        onProgressTick: suspend () -> Unit
    ) {
        val buffer = ByteArray(IO_BUFFER_SIZE)
        var attempt = 0
        var lastError: Exception? = null

        while (attempt <= MAX_CHUNK_RETRIES &&
            !pauseFlag.get() &&
            !cancelFlag.get() &&
            !fallbackToSingle.get() &&
            !fatalErrorFlag.get()
        ) {
            val reqStart: Long
            val reqEnd: Long
            synchronized(lock) {
                chunk.reservedByte = chunk.committedByte
                reqStart = chunk.committedByte
                reqEnd = chunk.endByte
                if (reqStart > reqEnd) {
                    chunk.completed = true
                    return
                }
            }

            val req = Request.Builder()
                .url(url)
                .header("Range", "bytes=$reqStart-$reqEnd")
                .apply { MediaHttpClient.applyHeaders(this, headers) }
                .build()

            val call = MediaHttpClient.downloadClient.newCall(req)
            try {
                call.execute().use { resp ->
                    when {
                        resp.code == 200 -> {
                            // Server ignored Range header — switch cleanly to single high-buffer stream
                            fallbackToSingle.set(true)
                            return
                        }
                        resp.code == 429 || resp.code == 503 -> {
                            val currentLimit = maxConcurrencyLimit.get()
                            if (currentLimit > 1) {
                                val nextLimit = maxOf(1, currentLimit / 2)
                                maxConcurrencyLimit.compareAndSet(currentLimit, nextLimit)
                                setActiveThreads(entityId, nextLimit)
                            }
                            throw RetryableHttpException("Rate-limited (HTTP ${resp.code})")
                        }
                        resp.code != 206 && !resp.isSuccessful -> {
                            error("Server returned HTTP ${resp.code}")
                        }
                    }

                    val body = resp.body ?: error("Empty response body")
                    BufferedInputStream(body.byteStream(), IO_BUFFER_SIZE).use { input ->
                        var brokeEarlyForSteal = false
                        readLoop@ while (!pauseFlag.get() &&
                            !cancelFlag.get() &&
                            !fallbackToSingle.get() &&
                            !fatalErrorFlag.get()
                        ) {
                            val read = input.read(buffer)
                            if (read == -1) break@readLoop

                            val writePos: Long
                            val allowedToWrite: Int
                            synchronized(lock) {
                                val remaining = chunk.endByte - chunk.reservedByte + 1L
                                if (remaining <= 0L) {
                                    brokeEarlyForSteal = true
                                    break@readLoop
                                }
                                allowedToWrite = minOf(read.toLong(), remaining).toInt()
                                writePos = chunk.reservedByte
                                chunk.reservedByte += allowedToWrite
                            }

                            var writeOk = false
                            try {
                                val byteBuf = ByteBuffer.wrap(buffer, 0, allowedToWrite)
                                var pos = writePos
                                while (byteBuf.hasRemaining()) {
                                    pos += channel.write(byteBuf, pos)
                                }
                                writeOk = true
                            } finally {
                                synchronized(lock) {
                                    if (writeOk) {
                                        chunk.committedByte += allowedToWrite
                                    } else {
                                        chunk.reservedByte = chunk.committedByte
                                    }
                                }
                            }

                            totalDownloaded.addAndGet(allowedToWrite.toLong())
                            onProgressTick()

                            if (allowedToWrite < read) {
                                brokeEarlyForSteal = true
                                break@readLoop
                            }
                        }
                        if (brokeEarlyForSteal) {
                            call.cancel()
                        }
                    }
                }

                // Completed this chunk cleanly (or paused/canceled)
                val done = synchronized(lock) { chunk.committedByte > chunk.endByte }
                if (done || pauseFlag.get() || cancelFlag.get() || fallbackToSingle.get()) {
                    return
                }
                // Premature EOF before endByte — retry from exact committedByte
                lastError = IllegalStateException("Stream ended early at ${chunk.committedByte}/${chunk.endByte}")
                attempt++
                delay(400L * attempt)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                synchronized(lock) { chunk.reservedByte = chunk.committedByte }
                lastError = e
                attempt++
                if (attempt <= MAX_CHUNK_RETRIES && !pauseFlag.get() && !cancelFlag.get()) {
                    val backoffMs = if (e is RetryableHttpException) 700L * (1L shl (attempt - 1)) else 400L * attempt
                    delay(backoffMs.coerceAtMost(5_000L))
                }
            }
        }

        if (!pauseFlag.get() && !cancelFlag.get() && !fallbackToSingle.get() && !fatalErrorFlag.get()) {
            throw lastError ?: IllegalStateException("Chunk ${chunk.chunkIndex} failed after retries")
        }
    }

    private class RetryableHttpException(message: String) : Exception(message)

    private fun isValidContiguousChunks(saved: List<DownloadChunkEntity>, totalBytes: Long): Boolean {
        val sorted = saved.sortedBy { it.startByte }
        var expectedStart = 0L
        for (c in sorted) {
            if (c.startByte != expectedStart) return false
            if (c.endByte < c.startByte || c.endByte >= totalBytes) return false
            if (c.currentByte < c.startByte || c.currentByte > c.endByte + 1L) return false
            expectedStart = c.endByte + 1L
        }
        return expectedStart == totalBytes
    }

    private suspend fun runSingleStreamDownload(
        entity: DownloadEntity,
        workDir: File,
        targetFile: File,
        headers: Map<String, String>,
        initialTotalBytes: Long,
        supportsRanges: Boolean,
        pauseFlag: AtomicBoolean,
        cancelFlag: AtomicBoolean
    ) {
        val singlePart = File(workDir, "single.part")
        var downloaded = if (singlePart.exists() && supportsRanges) singlePart.length() else 0L
        var totalBytes = initialTotalBytes
        val reqBuilder = Request.Builder().url(entity.sourceUrl)
        MediaHttpClient.applyHeaders(reqBuilder, headers)
        if (downloaded > 0L && supportsRanges) {
            reqBuilder.header("Range", "bytes=$downloaded-")
        }
        val lastEmit = AtomicLong(System.currentTimeMillis())
        val lastBytes = AtomicLong(downloaded)
        var emaSpeed = 0L

        setActiveThreads(entity.id, 1)
        downloadDao.updateProgress(
            id = entity.id,
            status = DownloadStatus.DOWNLOADING.name,
            progress = if (totalBytes > 0L) (downloaded.toFloat() / totalBytes).coerceIn(0f, 0.99f) else 0f,
            downloadedBytes = downloaded,
            totalBytes = totalBytes,
            speed = 0L
        )

        var activeDownloaded = downloaded
        var resp = MediaHttpClient.downloadClient.newCall(reqBuilder.build()).execute()
        if (resp.code == 416 && activeDownloaded > 0L) {
            resp.close()
            activeDownloaded = 0L
            singlePart.delete()
            val retryBuilder = Request.Builder().url(entity.sourceUrl)
            MediaHttpClient.applyHeaders(retryBuilder, headers)
            resp = MediaHttpClient.downloadClient.newCall(retryBuilder.build()).execute()
        }
        resp.use { r ->
            if (!r.isSuccessful && r.code != 206) {
                error("HTTP ${r.code} ${r.message}".trim())
            }
            if (r.code == 200 && activeDownloaded > 0L) {
                activeDownloaded = 0L
                singlePart.delete()
            }
            if (totalBytes <= 0L) {
                totalBytes = (r.header("Content-Length")?.toLongOrNull() ?: 0L) + activeDownloaded
            }
            val body = r.body ?: error("Empty response body")
            BufferedOutputStream(FileOutputStream(singlePart, activeDownloaded > 0L), IO_BUFFER_SIZE).use { out ->
                val buf = ByteArray(IO_BUFFER_SIZE)
                BufferedInputStream(body.byteStream(), IO_BUFFER_SIZE).use { input ->
                    while (!pauseFlag.get() && !cancelFlag.get()) {
                        val read = input.read(buf)
                        if (read == -1) break
                        out.write(buf, 0, read)
                        activeDownloaded += read
                        val now = System.currentTimeMillis()
                        val elapsed = now - lastEmit.get()
                        if (elapsed >= PROGRESS_EMIT_INTERVAL_MS) {
                            val inst = ((activeDownloaded - lastBytes.get()).coerceAtLeast(0L) * 1000L) / elapsed
                            emaSpeed = if (emaSpeed == 0L) inst else (emaSpeed * 3L + inst) / 4L
                            lastEmit.set(now)
                            lastBytes.set(activeDownloaded)
                            val p = if (totalBytes > 0L) (activeDownloaded.toFloat() / totalBytes).coerceIn(0f, 0.99f) else 0f
                            downloadDao.updateProgress(
                                id = entity.id,
                                status = DownloadStatus.DOWNLOADING.name,
                                progress = p,
                                downloadedBytes = activeDownloaded,
                                totalBytes = totalBytes,
                                speed = emaSpeed
                            )
                        }
                    }
                }
            }
        }
        if (pauseFlag.get() || cancelFlag.get()) {
            throw CancellationException("Paused or canceled")
        }
        if (!singlePart.renameTo(targetFile)) {
            singlePart.copyTo(targetFile, overwrite = true)
            singlePart.delete()
        }
    }

    /**
     * Saves in-browser generated blob:/data: bytes directly into the hidden Private Vault.
     */
    fun saveBytesToVault(
        fileName: String,
        mimeType: String,
        bytes: ByteArray,
        pageUrl: String,
        sourceUrl: String
    ) {
        val id = UUID.randomUUID().toString()
        val ext = fileName.substringAfterLast('.', "").lowercase().ifBlank { "bin" }
        val baseTitle = SmartUrlUtils.sanitizeFileName(
            fileName.substringBeforeLast('.', fileName),
            "Download"
        )
        val cleanMime = mimeType.ifBlank { "application/octet-stream" }
        val now = System.currentTimeMillis()
        scope.launch(Dispatchers.IO) {
            try {
                val targetFile = vaultStorage.createTargetFile(id, baseTitle, ext)
                FileOutputStream(targetFile).use { it.write(bytes) }
                val entity = DownloadEntity(
                    id = id,
                    title = baseTitle,
                    fileName = targetFile.name,
                    sourceUrl = sourceUrl,
                    pageUrl = pageUrl,
                    sourcePageUrl = pageUrl.takeIf { it.isNotBlank() },
                    downloadUrl = sourceUrl,
                    headersJson = "{}",
                    mimeType = cleanMime,
                    extension = ext,
                    isHls = false,
                    isDash = false,
                    qualityLabel = "Direct",
                    folderId = null,
                    status = DownloadStatus.COMPLETED.name,
                    progress = 1f,
                    downloadedBytes = bytes.size.toLong(),
                    totalBytes = bytes.size.toLong(),
                    localPath = targetFile.absolutePath,
                    createdAt = now,
                    updatedAt = now
                )
                downloadDao.upsert(entity)
                finalizeDownload(entity, targetFile)
            } catch (e: Exception) {
                android.util.Log.e("RonnyDownload", "Blob/data save failed for $fileName", e)
                val reason = e.message?.takeIf { it.isNotBlank() } ?: e::class.simpleName ?: "Could not save file"
                runCatching {
                    downloadDao.upsert(
                        DownloadEntity(
                            id = id,
                            title = baseTitle,
                            fileName = "$baseTitle.$ext",
                            sourceUrl = sourceUrl,
                            pageUrl = pageUrl,
                            sourcePageUrl = pageUrl.takeIf { it.isNotBlank() },
                            downloadUrl = sourceUrl,
                            mimeType = cleanMime,
                            extension = ext,
                            status = DownloadStatus.FAILED.name,
                            errorMessage = reason,
                            createdAt = now,
                            updatedAt = now
                        )
                    )
                }
                com.ronnyapps.ronnybrowser.ui.components.RonnyStatusPillController.show(
                    message = "Save failed: $reason",
                    icon = com.ronnyapps.ronnybrowser.ui.icons.RonnyIcons.Close,
                    tone = com.ronnyapps.ronnybrowser.ui.components.StatusPillTone.ERROR
                )
            }
        }
    }

    // -------------------------------------------------------------------------
    // Turbo-Charged HLS (.m3u8): 8–10 Concurrent Segments + Sequential Flush
    // -------------------------------------------------------------------------

    private suspend fun runHlsDownload(
        entity: DownloadEntity,
        pauseFlag: AtomicBoolean,
        cancelFlag: AtomicBoolean
    ) = withContext(Dispatchers.IO) {
        val headers = DetectedMedia.headersFromJson(entity.headersJson)
        val playlist = HlsParser.fetchAndParseMediaPlaylist(entity.sourceUrl, headers)
            ?: error("Could not parse HLS playlist.")

        if (playlist.isDrmProtected) {
            error(playlist.drmReason ?: "DRM-protected HLS stream cannot be downloaded.")
        }
        if (playlist.segments.isEmpty()) {
            error("HLS playlist contains no media segments.")
        }

        val workDir = vaultStorage.tempWorkDir(entity.id)
        val ext = if (playlist.isFmp4) "mp4" else "ts"
        val existingTarget = entity.localPath
            .takeIf { it.isNotBlank() && it.endsWith(".$ext") }
            ?.let { File(it) }
            ?.takeIf { it.parentFile?.absolutePath == vaultStorage.vaultDir.absolutePath }
        val targetFile = existingTarget ?: vaultStorage.createTargetFile(entity.id, entity.title, ext)
        val finalMime = if (playlist.isFmp4) "video/mp4" else "video/mp2t"

        val hlsMetaFile = File(workDir, "hls_meta.json")
        var nextWriteIndex = 0
        var flushedBytes = 0L
        if (hlsMetaFile.exists() && targetFile.exists()) {
            runCatching {
                val obj = JSONObject(hlsMetaFile.readText())
                if (obj.optString("playlistUrl") == playlist.playlistUrl &&
                    obj.optInt("totalSegments") == playlist.segments.size
                ) {
                    val savedIdx = obj.optInt("nextWriteIndex", 0)
                    val savedBytes = obj.optLong("flushedBytes", 0L)
                    if (savedIdx in 0..playlist.segments.size && savedBytes in 0L..targetFile.length()) {
                        nextWriteIndex = savedIdx
                        flushedBytes = savedBytes
                    }
                }
            }
        }
        // Truncate any partial tail left after an abrupt kill
        if (targetFile.exists()) {
            RandomAccessFile(targetFile, "rw").use { raf ->
                if (raf.length() != flushedBytes) raf.setLength(flushedBytes)
            }
        } else {
            nextWriteIndex = 0
            flushedBytes = 0L
        }

        downloadDao.updateTargetMeta(entity.id, targetFile.absolutePath, entity.totalBytes)

        // Write EXT-X-MAP init segment for fMP4 HLS streams before segment 0
        if (playlist.initMapUrl != null && nextWriteIndex == 0 && flushedBytes == 0L) {
            val initBytes = fetchBytesWithRetry(playlist.initMapUrl, headers)
            val decryptedInit = if (playlist.initKeyMethod == "AES-128" && playlist.initKeyUri != null) {
                decryptAes128(initBytes, playlist.initKeyUri, playlist.initKeyIvHex, 0L, headers)
            } else initBytes
            FileOutputStream(targetFile, false).use { it.write(decryptedInit) }
            flushedBytes = decryptedInit.size.toLong()
            saveHlsMeta(hlsMetaFile, playlist.playlistUrl, playlist.segments.size, 0, flushedBytes)
        }

        val totalSegments = playlist.segments.size
        val hlsConcurrency = when {
            !multiThreadedEnabled -> 1
            configuredThreadCount >= 8 -> 10
            configuredThreadCount >= 6 -> 8
            else -> configuredThreadCount.coerceIn(4, 10)
        }
        setActiveThreads(entity.id, hlsConcurrency)

        val completedSegments = AtomicInteger(nextWriteIndex)
        val totalDownloadedBytes = AtomicLong(flushedBytes)
        val memoryRing = ConcurrentHashMap<Int, ByteArray>()
        val memoryBytesUsed = AtomicLong(0L)
        val flushSignal = Channel<Unit>(Channel.CONFLATED)

        // Count previously buffered on-disk segments past nextWriteIndex for accurate resume UI
        for (i in nextWriteIndex until totalSegments) {
            val segFile = File(workDir, "seg_${String.format("%06d", i)}.bin")
            if (segFile.exists() && segFile.length() > 0L) {
                completedSegments.incrementAndGet()
                totalDownloadedBytes.addAndGet(segFile.length())
            }
        }

        val lastEmitTime = AtomicLong(System.currentTimeMillis())
        val lastEmitBytes = AtomicLong(totalDownloadedBytes.get())
        val emaSpeed = AtomicLong(0L)

        suspend fun emitHlsProgress(force: Boolean = false) {
            val now = System.currentTimeMillis()
            val prev = lastEmitTime.get()
            val elapsed = now - prev
            if (!force && elapsed < PROGRESS_EMIT_INTERVAL_MS) return
            if (!force && !lastEmitTime.compareAndSet(prev, now)) return
            if (force) lastEmitTime.set(now)

            val done = completedSegments.get()
            val bytes = totalDownloadedBytes.get()
            val prevBytes = lastEmitBytes.getAndSet(bytes)
            val inst = if (elapsed > 0L) ((bytes - prevBytes).coerceAtLeast(0L) * 1000L) / elapsed else 0L
            val prevSpd = emaSpeed.get()
            emaSpeed.set(if (prevSpd == 0L) inst else (prevSpd * 3L + inst) / 4L)
            val frac = (done.toFloat() / totalSegments.toFloat()).coerceIn(0f, 0.99f)
            val estTotal = if (frac > 0.05f) (bytes / frac).toLong() else entity.totalBytes
            downloadDao.updateProgress(
                id = entity.id,
                status = DownloadStatus.DOWNLOADING.name,
                progress = frac,
                downloadedBytes = bytes,
                totalBytes = maxOf(estTotal, bytes),
                speed = emaSpeed.get()
            )
        }

        val writerIndex = AtomicInteger(nextWriteIndex)
        val writerBytes = AtomicLong(flushedBytes)
        val allFetched = AtomicBoolean(false)
        val semaphore = Semaphore(hlsConcurrency)
        val diskBuf = ByteArray(IO_BUFFER_SIZE)

        coroutineScope {
            // Sequential writer flushes consecutive completed segments straight into the Vault file
            val writerJob = async(Dispatchers.IO) {
                BufferedOutputStream(FileOutputStream(targetFile, flushedBytes > 0L), IO_BUFFER_SIZE).use { out ->
                    var curIdx = writerIndex.get()
                    var curBytes = writerBytes.get()
                    while (curIdx < totalSegments && !cancelFlag.get()) {
                        var wroteAny = false
                        while (curIdx < totalSegments && !cancelFlag.get()) {
                            val memBytes = memoryRing.remove(curIdx)
                            if (memBytes != null) {
                                memoryBytesUsed.addAndGet(-memBytes.size.toLong())
                                out.write(memBytes)
                                curBytes += memBytes.size.toLong()
                                curIdx++
                                wroteAny = true
                                continue
                            }
                            val segFile = File(workDir, "seg_${String.format("%06d", curIdx)}.bin")
                            if (segFile.exists() && segFile.length() > 0L) {
                                FileInputStream(segFile).use { inp ->
                                    while (true) {
                                        val r = inp.read(diskBuf)
                                        if (r == -1) break
                                        out.write(diskBuf, 0, r)
                                        curBytes += r.toLong()
                                    }
                                }
                                segFile.delete()
                                curIdx++
                                wroteAny = true
                                continue
                            }
                            break
                        }
                        if (wroteAny) {
                            out.flush()
                            writerIndex.set(curIdx)
                            writerBytes.set(curBytes)
                            saveHlsMeta(hlsMetaFile, playlist.playlistUrl, totalSegments, curIdx, curBytes)
                        }
                        if (curIdx >= totalSegments) break
                        if (allFetched.get() || pauseFlag.get()) {
                            // Final drain check after producers exit
                            val nextMem = memoryRing.containsKey(curIdx)
                            val nextFile = File(workDir, "seg_${String.format("%06d", curIdx)}.bin").let {
                                it.exists() && it.length() > 0L
                            }
                            if (!nextMem && !nextFile) break
                        } else {
                            flushSignal.receiveCatching()
                        }
                    }
                }
            }

            try {
                val jobs = playlist.segments.drop(nextWriteIndex).map { seg ->
                    async(Dispatchers.IO) {
                        if (pauseFlag.get() || cancelFlag.get()) return@async
                        val segFile = File(workDir, "seg_${String.format("%06d", seg.index)}.bin")
                        if (segFile.exists() && segFile.length() > 0L) {
                            flushSignal.trySend(Unit)
                            return@async
                        }

                        semaphore.withPermit {
                            if (pauseFlag.get() || cancelFlag.get()) return@withPermit
                            val rawBytes = fetchBytesWithRetry(seg.url, headers)
                            val finalBytes = if (seg.keyMethod == "AES-128" && !seg.keyUri.isNullOrBlank()) {
                                decryptAes128(rawBytes, seg.keyUri, seg.keyIvHex, seg.mediaSequence, headers)
                            } else {
                                rawBytes
                            }

                            val windowDelta = seg.index - writerIndex.get()
                            val keepInMemory = windowDelta in 0 until HLS_MEMORY_WINDOW &&
                                (memoryBytesUsed.get() + finalBytes.size.toLong()) <= HLS_MEMORY_MAX_BYTES

                            if (keepInMemory) {
                                memoryBytesUsed.addAndGet(finalBytes.size.toLong())
                                memoryRing[seg.index] = finalBytes
                            } else {
                                val tmp = File(workDir, "seg_${String.format("%06d", seg.index)}.tmp")
                                tmp.writeBytes(finalBytes)
                                tmp.renameTo(segFile)
                            }
                            flushSignal.trySend(Unit)

                            completedSegments.incrementAndGet()
                            totalDownloadedBytes.addAndGet(finalBytes.size.toLong())
                            emitHlsProgress(false)
                        }
                    }
                }
                jobs.awaitAll()
            } finally {
                allFetched.set(true)
                flushSignal.trySend(Unit)
                flushSignal.close()
                writerJob.await()
            }
        }

        if (pauseFlag.get() || cancelFlag.get()) {
            if (!cancelFlag.get()) {
                // Persist any still-in-memory out-of-order segments to disk so resume doesn't lose them
                memoryRing.forEach { (idx, bytes) ->
                    val segFile = File(workDir, "seg_${String.format("%06d", idx)}.bin")
                    if (!segFile.exists()) {
                        runCatching { segFile.writeBytes(bytes) }
                    }
                }
                emitHlsProgress(true)
            }
            throw CancellationException("Paused or canceled")
        }

        if (writerIndex.get() < totalSegments) {
            error("Missing HLS segment #${writerIndex.get()} during assembly")
        }

        val updatedEntity = entity.copy(
            extension = ext,
            mimeType = finalMime,
            fileName = "${entity.title}.$ext",
            localPath = targetFile.absolutePath,
            durationMs = if (entity.durationMs > 0L) entity.durationMs else playlist.totalDurationMs
        )
        downloadDao.updateStreamMeta(
            id = updatedEntity.id,
            extension = ext,
            mimeType = finalMime,
            fileName = updatedEntity.fileName,
            localPath = targetFile.absolutePath,
            durationMs = updatedEntity.durationMs
        )
        finalizeDownload(updatedEntity, targetFile)
    }

    private fun saveHlsMeta(
        metaFile: File,
        playlistUrl: String,
        totalSegments: Int,
        nextWriteIndex: Int,
        flushedBytes: Long
    ) {
        runCatching {
            val obj = JSONObject()
            obj.put("playlistUrl", playlistUrl)
            obj.put("totalSegments", totalSegments)
            obj.put("nextWriteIndex", nextWriteIndex)
            obj.put("flushedBytes", flushedBytes)
            metaFile.writeText(obj.toString())
        }
    }

    private suspend fun finalizeDownload(entity: DownloadEntity, targetFile: File) {
        vaultStorage.cleanupTemp(entity.id)
        downloadChunkDao?.deleteForDownload(entity.id)
        val isAudio = entity.mimeType.startsWith("audio/")
        val (thumbPath, detectedDuration) = vaultStorage.extractMetadataAndThumbnail(
            downloadId = entity.id,
            mediaFile = targetFile,
            isAudio = isAudio
        )
        val finalDuration = if (detectedDuration > 0L) detectedDuration else entity.durationMs
        val finalSize = targetFile.length()
        downloadDao.markCompleted(
            id = entity.id,
            localPath = targetFile.absolutePath,
            thumbnailPath = thumbPath,
            finalSize = finalSize,
            durationMs = finalDuration
        )
        _recentlyCompletedIds.update { it + entity.id }

        // Launch link preservation asynchronously so the 8-thread download & playback finish instantly
        val srcPage = entity.effectiveSourcePageUrl
        val dlUrl = entity.effectiveDownloadUrl
        scope.launch(Dispatchers.IO) {
            recordLinksAndFingerprint(
                downloadId = entity.id,
                targetFile = targetFile,
                fileName = entity.fileName,
                sourcePageUrl = srcPage,
                downloadUrl = dlUrl,
                embedMp4 = Mp4MetadataHelper.supportsEmbedding(entity.extension)
            )
        }

        com.ronnyapps.ronnybrowser.ui.components.RonnyStatusPillController.show(
            message = "Saved to Vault • Tap to Play",
            icon = com.ronnyapps.ronnybrowser.ui.icons.RonnyIcons.CheckCircle,
            tone = com.ronnyapps.ronnybrowser.ui.components.StatusPillTone.SUCCESS,
            durationMs = 3600L,
            onTap = {
                val intent = Intent(context, com.ronnyapps.ronnybrowser.player.PlayerActivity::class.java).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    putExtra(com.ronnyapps.ronnybrowser.player.PlayerActivity.EXTRA_URL, targetFile.absolutePath)
                    putExtra(com.ronnyapps.ronnybrowser.player.PlayerActivity.EXTRA_TITLE, entity.title)
                    putExtra(com.ronnyapps.ronnybrowser.player.PlayerActivity.EXTRA_IS_LOCAL, true)
                    putExtra(com.ronnyapps.ronnybrowser.player.PlayerActivity.EXTRA_VIDEO_ID, entity.id)
                }
                context.startActivity(intent)
            }
        )
    }

    private suspend fun recordLinksAndFingerprint(
        downloadId: String,
        targetFile: File,
        fileName: String,
        sourcePageUrl: String?,
        downloadUrl: String?,
        embedMp4: Boolean
    ) {
        if (!targetFile.exists()) return
        if (embedMp4 && (!sourcePageUrl.isNullOrBlank() || !downloadUrl.isNullOrBlank())) {
            val existingEmbedded = Mp4MetadataHelper.readRonnyMetadata(targetFile)
            val alreadyHas = (sourcePageUrl.isNullOrBlank() || existingEmbedded?.sourcePageUrl == sourcePageUrl) &&
                (downloadUrl.isNullOrBlank() || existingEmbedded?.downloadUrl == downloadUrl)
            if (!alreadyHas) {
                Mp4MetadataHelper.embedRonnyMetadata(targetFile, sourcePageUrl, downloadUrl)
            }
        }
        val sha256 = Mp4MetadataHelper.computeSha256(targetFile) ?: return
        downloadDao.updateFileSha256(downloadId, sha256)
        if (!sourcePageUrl.isNullOrBlank() || !downloadUrl.isNullOrBlank()) {
            ledgerDao?.upsert(
                com.ronnyapps.ronnybrowser.data.local.DownloadSourceLedgerEntity(
                    fileSha256 = sha256,
                    sourcePageUrl = sourcePageUrl,
                    downloadUrl = downloadUrl,
                    originalFileName = fileName
                )
            )
        }
    }

    /**
     * Ensures an MP4/M4V/M4A file carries embedded `ronny_source_url` / `ronny_download_url` metadata
     * AND updates the persistent SHA-256 ledger before exporting to public device storage.
     */
    suspend fun ensureEmbeddedAndLedgerSynced(item: DownloadEntity): Unit = withContext(Dispatchers.IO) {
        val file = File(item.localPath)
        if (!file.exists()) return@withContext
        recordLinksAndFingerprint(
            downloadId = item.id,
            targetFile = file,
            fileName = item.fileName,
            sourcePageUrl = item.effectiveSourcePageUrl,
            downloadUrl = item.effectiveDownloadUrl,
            embedMp4 = Mp4MetadataHelper.supportsEmbedding(item.extension)
        )
    }

    /**
     * Imports user-selected local files strictly into the Private Vault and recovers their original
     * `sourcePageUrl` / `downloadUrl` automatically from embedded MP4 metadata (Layer B) and the
     * persistent Room SHA-256 fingerprint ledger (Layer A).
     */
    suspend fun importFilesToVault(
        uris: List<android.net.Uri>,
        targetFolderId: Long? = null
    ): Pair<Int, Int> = withContext(Dispatchers.IO) {
        vaultStorage.ensureInitialized()
        var importedCount = 0
        var restoredLinkCount = 0

        uris.forEach { uri ->
            runCatching {
                val resolver = context.contentResolver
                var displayName = "Imported_${System.currentTimeMillis()}"
                var mimeType = resolver.getType(uri) ?: "video/mp4"
                resolver.query(
                    uri,
                    arrayOf(android.provider.OpenableColumns.DISPLAY_NAME),
                    null, null, null
                )?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val name = cursor.getString(0)
                        if (!name.isNullOrBlank()) displayName = name
                    }
                }
                val ext = displayName.substringAfterLast('.', "").lowercase()
                    .takeIf { it.length in 2..5 && it.all(Char::isLetterOrDigit) }
                    ?: when {
                        mimeType.startsWith("audio/") -> "mp3"
                        mimeType.contains("webm") -> "webm"
                        mimeType.contains("matroska") -> "mkv"
                        else -> "mp4"
                    }
                if (mimeType == "application/octet-stream") {
                    mimeType = when (ext) {
                        "mp3" -> "audio/mpeg"
                        "m4a" -> "audio/mp4"
                        "webm" -> "video/webm"
                        "mkv" -> "video/x-matroska"
                        else -> "video/mp4"
                    }
                }

                val baseTitle = SmartUrlUtils.sanitizeFileName(displayName.substringBeforeLast('.'), "Imported Video")
                val id = UUID.randomUUID().toString()
                val destFile = vaultStorage.createTargetFile(id, baseTitle, ext)

                resolver.openInputStream(uri)?.use { input ->
                    java.io.BufferedOutputStream(FileOutputStream(destFile), IO_BUFFER_SIZE).use { out ->
                        val buf = ByteArray(IO_BUFFER_SIZE)
                        while (true) {
                            val r = input.read(buf)
                            if (r == -1) break
                            out.write(buf, 0, r)
                        }
                    }
                } ?: return@runCatching

                // Dual-layer recovery: Layer B (embedded MP4 tags) + Layer A (SHA-256 ledger)
                val embedded = if (Mp4MetadataHelper.supportsEmbedding(ext)) {
                    Mp4MetadataHelper.readRonnyMetadata(destFile)
                } else null
                val sha256 = Mp4MetadataHelper.computeSha256(destFile)
                val ledgerEntry = sha256?.let { ledgerDao?.getBySha256(it) }

                val restoredSource = embedded?.sourcePageUrl?.takeIf { it.isNotBlank() }
                    ?: ledgerEntry?.sourcePageUrl?.takeIf { it.isNotBlank() }
                val restoredDownload = embedded?.downloadUrl?.takeIf { it.isNotBlank() }
                    ?: ledgerEntry?.downloadUrl?.takeIf { it.isNotBlank() }

                val isAudio = mimeType.startsWith("audio/")
                val (thumbPath, detectedDuration) = vaultStorage.extractMetadataAndThumbnail(
                    downloadId = id,
                    mediaFile = destFile,
                    isAudio = isAudio
                )

                val entity = DownloadEntity(
                    id = id,
                    title = baseTitle,
                    fileName = "$baseTitle.$ext",
                    sourceUrl = restoredDownload.orEmpty(),
                    pageUrl = restoredSource.orEmpty(),
                    sourcePageUrl = restoredSource,
                    downloadUrl = restoredDownload.orEmpty(),
                    fileSha256 = sha256,
                    mimeType = mimeType,
                    extension = ext,
                    folderId = targetFolderId,
                    status = DownloadStatus.COMPLETED.name,
                    progress = 1f,
                    downloadedBytes = destFile.length(),
                    totalBytes = destFile.length(),
                    durationMs = detectedDuration,
                    localPath = destFile.absolutePath,
                    thumbnailPath = thumbPath
                )
                downloadDao.upsert(entity)

                // Backfill ledger if recovered solely from embedded metadata
                if (sha256 != null && ledgerEntry == null && (restoredSource != null || restoredDownload != null)) {
                    ledgerDao?.upsert(
                        com.ronnyapps.ronnybrowser.data.local.DownloadSourceLedgerEntity(
                            fileSha256 = sha256,
                            sourcePageUrl = restoredSource,
                            downloadUrl = restoredDownload,
                            originalFileName = entity.fileName
                        )
                    )
                }

                importedCount++
                if (restoredSource != null || restoredDownload != null) restoredLinkCount++
            }
        }
        importedCount to restoredLinkCount
    }

    private fun fetchBytesWithRetry(url: String, headers: Map<String, String>, retries: Int = 4): ByteArray {
        var lastError: Exception? = null
        val buf = ByteArray(IO_BUFFER_SIZE)
        repeat(retries) { attempt ->
            try {
                val req = Request.Builder()
                    .url(url)
                    .get()
                    .apply { MediaHttpClient.applyHeaders(this, headers) }
                    .build()
                MediaHttpClient.downloadClient.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) error("HTTP ${resp.code} fetching segment")
                    val body = resp.body ?: error("Empty segment body")
                    val expected = body.contentLength().takeIf { it > 0L && it <= 16L * 1024L * 1024L }?.toInt()
                        ?: (256 * 1024)
                    val out = ByteArrayOutputStream(expected)
                    BufferedInputStream(body.byteStream(), IO_BUFFER_SIZE).use { input ->
                        while (true) {
                            val r = input.read(buf)
                            if (r == -1) break
                            out.write(buf, 0, r)
                        }
                    }
                    return out.toByteArray()
                }
            } catch (e: Exception) {
                lastError = e
                Thread.sleep((300L * (1L shl attempt)).coerceAtMost(3_000L))
            }
        }
        throw lastError ?: IllegalStateException("Failed fetching HLS segment")
    }

    private fun decryptAes128(
        data: ByteArray,
        keyUri: String,
        ivHex: String?,
        mediaSequence: Long,
        headers: Map<String, String>
    ): ByteArray {
        val keyBytes = keyCache.getOrPut(keyUri) {
            fetchBytesWithRetry(keyUri, headers)
        }
        require(keyBytes.size == 16) { "Invalid AES-128 key length: ${keyBytes.size}" }
        val ivBytes = if (!ivHex.isNullOrBlank()) {
            val clean = ivHex.removePrefix("0x").removePrefix("0X").padStart(32, '0')
            ByteArray(16) { i -> clean.substring(i * 2, i * 2 + 2).toInt(16).toByte() }
        } else {
            val bi = BigInteger.valueOf(mediaSequence).toByteArray()
            ByteArray(16).also { out ->
                val srcPos = (bi.size - 16).coerceAtLeast(0)
                val destPos = (16 - bi.size).coerceAtLeast(0)
                val len = minOf(bi.size, 16)
                System.arraycopy(bi, srcPos, out, destPos, len)
            }
        }
        val cipher = Cipher.getInstance("AES/CBC/PKCS5Padding")
        cipher.init(Cipher.DECRYPT_MODE, SecretKeySpec(keyBytes, "AES"), IvParameterSpec(ivBytes))
        return cipher.doFinal(data)
    }
}
