package com.ronnyapps.ronnybrowser.download

import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat
import com.ronnyapps.ronnybrowser.core.SmartUrlUtils
import com.ronnyapps.ronnybrowser.data.local.DownloadDao
import com.ronnyapps.ronnybrowser.data.local.DownloadEntity
import com.ronnyapps.ronnybrowser.data.local.DownloadStatus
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
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import okhttp3.Request
import org.json.JSONObject
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.RandomAccessFile
import java.math.BigInteger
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
    val vaultStorage: VaultStorage,
    private val settingsRepository: SettingsRepository,
    private val videoMarkerDao: com.ronnyapps.ronnybrowser.data.local.VideoMarkerDao? = null
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val activeJobs = ConcurrentHashMap<String, Job>()
    private val pauseFlags = ConcurrentHashMap<String, AtomicBoolean>()
    private val cancelFlags = ConcurrentHashMap<String, AtomicBoolean>()
    private val keyCache = ConcurrentHashMap<String, ByteArray>()

    @Volatile
    private var maxConcurrent = 3

    private val _aggregateProgress = MutableStateFlow(AggregateDownloadProgress())
    val aggregateProgress: StateFlow<AggregateDownloadProgress> = _aggregateProgress.asStateFlow()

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
                maxConcurrent = s.maxConcurrentDownloads.coerceIn(1, 5)
            }
        }
        scope.launch {
            // Mark orphaned downloading tasks from abrupt app kill as paused so users can resume
            val orphaned = downloadDao.getInProgress()
            orphaned.forEach { entity ->
                if (!activeJobs.containsKey(entity.id)) {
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
                val active = list.filter {
                    it.downloadStatus == DownloadStatus.DOWNLOADING ||
                        it.downloadStatus == DownloadStatus.MERGING ||
                        it.downloadStatus == DownloadStatus.QUEUED
                }
                if (active.isEmpty()) {
                    _aggregateProgress.value = AggregateDownloadProgress()
                } else {
                    val avg = active.map { it.progress.coerceIn(0f, 1f) }.average().toFloat()
                    val spd = active.sumOf { it.speedBytesPerSec }
                    _aggregateProgress.value = AggregateDownloadProgress(
                        activeCount = active.size,
                        averageProgress = avg,
                        totalSpeedBytesPerSec = spd
                    )
                }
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
        durationMs: Long = media.durationMs
    ): String {
        val id = UUID.randomUUID().toString()
        val isHls = media.kind == MediaKind.HLS || overrideUrl.lowercase().contains(".m3u8")
        val isDash = media.kind == MediaKind.DASH || overrideUrl.lowercase().contains(".mpd")
        val ext = when {
            isHls -> "ts"
            media.isAudio -> media.extension.ifBlank { "mp3" }
            else -> media.extension.ifBlank { "mp4" }
        }
        val cleanTitle = SmartUrlUtils.sanitizeFileName(customTitle, "Video")
        val fileName = "$cleanTitle.$ext"

        val entity = DownloadEntity(
            id = id,
            title = cleanTitle,
            fileName = fileName,
            sourceUrl = overrideUrl,
            pageUrl = media.pageUrl,
            headersJson = media.headersToJson(),
            mimeType = if (isHls) "video/mp2t" else media.mimeType,
            extension = ext,
            isHls = isHls,
            isDash = isDash,
            qualityLabel = qualityLabel,
            folderId = folderId,
            status = DownloadStatus.QUEUED.name,
            totalBytes = estimatedSizeBytes.coerceAtLeast(0L),
            durationMs = durationMs
        )

        scope.launch {
            downloadDao.upsert(entity)
            startDownloadService()
            scheduleNext()
        }
        return id
    }

    fun pause(id: String) {
        pauseFlags[id]?.set(true)
        activeJobs[id]?.cancel()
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
        scope.launch {
            val current = downloadDao.getById(id) ?: return@launch
            downloadDao.updateProgress(
                id = id,
                status = DownloadStatus.QUEUED.name,
                progress = current.progress,
                downloadedBytes = current.downloadedBytes,
                totalBytes = current.totalBytes,
                speed = 0L,
                error = null
            )
            startDownloadService()
            scheduleNext()
        }
    }

    fun cancel(id: String) {
        cancelFlags[id]?.set(true)
        activeJobs[id]?.cancel()
        scope.launch {
            val current = downloadDao.getById(id)
            if (current != null) {
                vaultStorage.deleteFileAndThumb(current.localPath, current.thumbnailPath)
            }
            vaultStorage.cleanupTemp(id)
            downloadDao.deleteById(id)
            pauseFlags.remove(id)
            cancelFlags.remove(id)
            activeJobs.remove(id)
            scheduleNext()
        }
    }

    fun deleteVaultItems(ids: List<String>) {
        scope.launch {
            ids.forEach { id ->
                val item = downloadDao.getById(id)
                if (item != null) {
                    vaultStorage.deleteFileAndThumb(item.localPath, item.thumbnailPath)
                }
                vaultStorage.cleanupTemp(id)
            }
            downloadDao.deleteByIds(ids)
            videoMarkerDao?.deleteForVideos(ids)
        }
    }

    fun hasActiveJobs(): Boolean = activeJobs.isNotEmpty()

    private fun startDownloadService() {
        runCatching {
            val intent = Intent(context, DownloadForegroundService::class.java).apply {
                action = DownloadForegroundService.ACTION_START_QUEUE
            }
            ContextCompat.startForegroundService(context, intent)
        }
    }

    internal suspend fun scheduleNext() {
        val runningCount = activeJobs.count { it.value.isActive }
        val slots = (maxConcurrent - runningCount).coerceAtLeast(0)
        if (slots == 0) return

        val all = downloadDao.getInProgress()
        val queued = all.filter { it.downloadStatus == DownloadStatus.QUEUED && !activeJobs.containsKey(it.id) }
            .take(slots)

        queued.forEach { entity ->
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
                if (entity.isHls) {
                    runHlsDownload(entity, pauseFlag, cancelFlag)
                } else {
                    runDirectDownload(entity, pauseFlag, cancelFlag)
                }
            } catch (_: CancellationException) {
                if (cancelFlag.get()) {
                    vaultStorage.cleanupTemp(entity.id)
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
                if (!pauseFlag.get() && !cancelFlag.get()) {
                    val cur = downloadDao.getById(entity.id)
                    downloadDao.updateProgress(
                        id = entity.id,
                        status = DownloadStatus.FAILED.name,
                        progress = cur?.progress ?: 0f,
                        downloadedBytes = cur?.downloadedBytes ?: 0L,
                        totalBytes = cur?.totalBytes ?: 0L,
                        speed = 0L,
                        error = e.message ?: "Download failed"
                    )
                }
            } finally {
                activeJobs.remove(entity.id)
                pauseFlags.remove(entity.id)
                cancelFlags.remove(entity.id)
                scheduleNext()
            }
        }
        activeJobs[entity.id] = job
    }

    private suspend fun runDirectDownload(
        entity: DownloadEntity,
        pauseFlag: AtomicBoolean,
        cancelFlag: AtomicBoolean
    ) = withContext(Dispatchers.IO) {
        val headers = DetectedMedia.headersFromJson(entity.headersJson)
        val workDir = vaultStorage.tempWorkDir(entity.id)
        val metaFile = File(workDir, "meta.json")

        // Probe server for total size & byte-range support
        var totalBytes = entity.totalBytes
        var supportsRanges = false
        val probeReq = Request.Builder()
            .url(entity.sourceUrl)
            .header("Range", "bytes=0-0")
            .apply { MediaHttpClient.applyHeaders(this, headers) }
            .build()

        try {
            MediaHttpClient.client.newCall(probeReq).execute().use { resp ->
                if (resp.code == 206) {
                    supportsRanges = true
                    val cr = resp.header("Content-Range") // bytes 0-0/12345
                    val parsedTotal = cr?.substringAfter('/')?.toLongOrNull()
                    if (parsedTotal != null && parsedTotal > 0L) {
                        totalBytes = parsedTotal
                    }
                } else if (resp.isSuccessful) {
                    val cl = resp.header("Content-Length")?.toLongOrNull() ?: 0L
                    if (cl > 0L) totalBytes = cl
                    supportsRanges = resp.header("Accept-Ranges")?.equals("bytes", ignoreCase = true) == true
                }
            }
        } catch (_: Exception) {
            // Fall through to normal GET
        }

        val targetFile = vaultStorage.createTargetFile(entity.id, entity.title, entity.extension)
        val useMultiThread = supportsRanges && totalBytes >= 2L * 1024L * 1024L
        val threadCount = 4

        downloadDao.updateProgress(
            id = entity.id,
            status = DownloadStatus.DOWNLOADING.name,
            progress = 0f,
            downloadedBytes = 0L,
            totalBytes = totalBytes,
            speed = 0L
        )

        if (useMultiThread) {
            val chunkSize = (totalBytes + threadCount - 1) / threadCount
            val chunkProgress = LongArray(threadCount)
            if (metaFile.exists()) {
                runCatching {
                    val obj = JSONObject(metaFile.readText())
                    if (obj.optLong("totalBytes") == totalBytes) {
                        val arr = obj.optJSONArray("chunks")
                        if (arr != null && arr.length() == threadCount) {
                            for (i in 0 until threadCount) chunkProgress[i] = arr.optLong(i, 0L)
                        }
                    }
                }
            }

            val totalDownloaded = AtomicLong(chunkProgress.sum())
            val lastEmitTime = AtomicLong(System.currentTimeMillis())
            val lastEmitBytes = AtomicLong(totalDownloaded.get())
            val emaSpeed = AtomicLong(0L)

            suspend fun persistAndEmit(force: Boolean = false) {
                val now = System.currentTimeMillis()
                val elapsed = now - lastEmitTime.get()
                if (!force && elapsed < 350L) return
                val curBytes = totalDownloaded.get()
                val deltaBytes = (curBytes - lastEmitBytes.get()).coerceAtLeast(0L)
                if (elapsed > 0L) {
                    val instSpeed = (deltaBytes * 1000L) / elapsed
                    val prev = emaSpeed.get()
                    val smoothed = if (prev == 0L) instSpeed else ((prev * 3 + instSpeed) / 4)
                    emaSpeed.set(smoothed)
                }
                lastEmitTime.set(now)
                lastEmitBytes.set(curBytes)
                val progress = if (totalBytes > 0L) (curBytes.toFloat() / totalBytes).coerceIn(0f, 0.99f) else 0f

                runCatching {
                    val obj = JSONObject()
                    obj.put("totalBytes", totalBytes)
                    val arr = org.json.JSONArray()
                    chunkProgress.forEach { arr.put(it) }
                    obj.put("chunks", arr)
                    metaFile.writeText(obj.toString())
                }

                downloadDao.updateProgress(
                    id = entity.id,
                    status = DownloadStatus.DOWNLOADING.name,
                    progress = progress,
                    downloadedBytes = curBytes,
                    totalBytes = totalBytes,
                    speed = emaSpeed.get()
                )
            }

            coroutineScope {
                val jobs = (0 until threadCount).map { idx ->
                    async(Dispatchers.IO) {
                        val start = idx * chunkSize
                        val end = minOf((idx + 1) * chunkSize - 1, totalBytes - 1)
                        if (start > end) return@async
                        val partFile = File(workDir, "part_$idx.bin")
                        var downloadedInPart = if (partFile.exists()) partFile.length() else 0L
                        val expectedLen = end - start + 1
                        if (downloadedInPart >= expectedLen) {
                            chunkProgress[idx] = expectedLen
                            return@async
                        }
                        chunkProgress[idx] = downloadedInPart
                        val rangeStart = start + downloadedInPart
                        val req = Request.Builder()
                            .url(entity.sourceUrl)
                            .header("Range", "bytes=$rangeStart-$end")
                            .apply { MediaHttpClient.applyHeaders(this, headers) }
                            .build()

                        MediaHttpClient.client.newCall(req).execute().use { resp ->
                            if (!resp.isSuccessful && resp.code != 206) {
                                error("Server returned HTTP ${resp.code}")
                            }
                            val body = resp.body ?: error("Empty response body")
                            RandomAccessFile(partFile, "rw").use { raf ->
                                raf.seek(downloadedInPart)
                                val buffer = ByteArray(32 * 1024)
                                body.byteStream().use { input ->
                                    while (!pauseFlag.get() && !cancelFlag.get()) {
                                        val read = input.read(buffer)
                                        if (read == -1) break
                                        raf.write(buffer, 0, read)
                                        downloadedInPart += read
                                        chunkProgress[idx] = downloadedInPart
                                        totalDownloaded.addAndGet(read.toLong())
                                        persistAndEmit(false)
                                    }
                                }
                            }
                        }
                    }
                }
                jobs.awaitAll()
            }

            if (pauseFlag.get() || cancelFlag.get()) {
                persistAndEmit(true)
                throw CancellationException("Paused or canceled")
            }

            // Merge parts into Vault file
            downloadDao.updateProgress(
                id = entity.id,
                status = DownloadStatus.MERGING.name,
                progress = 0.99f,
                downloadedBytes = totalDownloaded.get(),
                totalBytes = totalBytes,
                speed = 0L
            )
            FileOutputStream(targetFile).use { out ->
                val buf = ByteArray(64 * 1024)
                for (idx in 0 until threadCount) {
                    val part = File(workDir, "part_$idx.bin")
                    if (part.exists()) {
                        FileInputStream(part).use { inp ->
                            while (true) {
                                val r = inp.read(buf)
                                if (r == -1) break
                                out.write(buf, 0, r)
                            }
                        }
                    }
                }
            }
        } else {
            // Single-stream fallback with resume support
            val singlePart = File(workDir, "single.part")
            var downloaded = if (singlePart.exists() && supportsRanges) singlePart.length() else 0L
            val reqBuilder = Request.Builder().url(entity.sourceUrl)
            MediaHttpClient.applyHeaders(reqBuilder, headers)
            if (downloaded > 0L && supportsRanges) {
                reqBuilder.header("Range", "bytes=$downloaded-")
            }
            val lastEmit = AtomicLong(System.currentTimeMillis())
            val lastBytes = AtomicLong(downloaded)
            var emaSpeed = 0L

            MediaHttpClient.client.newCall(reqBuilder.build()).execute().use { resp ->
                if (!resp.isSuccessful && resp.code != 206) {
                    error("Server returned HTTP ${resp.code}")
                }
                if (resp.code == 200 && downloaded > 0L) {
                    downloaded = 0L
                    singlePart.delete()
                }
                if (totalBytes <= 0L) {
                    totalBytes = (resp.header("Content-Length")?.toLongOrNull() ?: 0L) + downloaded
                }
                val body = resp.body ?: error("Empty response body")
                FileOutputStream(singlePart, downloaded > 0L).use { out ->
                    val buf = ByteArray(32 * 1024)
                    body.byteStream().use { input ->
                        while (!pauseFlag.get() && !cancelFlag.get()) {
                            val read = input.read(buf)
                            if (read == -1) break
                            out.write(buf, 0, read)
                            downloaded += read
                            val now = System.currentTimeMillis()
                            val elapsed = now - lastEmit.get()
                            if (elapsed >= 350L) {
                                val inst = ((downloaded - lastBytes.get()) * 1000L) / elapsed
                                emaSpeed = if (emaSpeed == 0L) inst else (emaSpeed * 3 + inst) / 4
                                lastEmit.set(now)
                                lastBytes.set(downloaded)
                                val p = if (totalBytes > 0L) (downloaded.toFloat() / totalBytes).coerceIn(0f, 0.99f) else 0f
                                downloadDao.updateProgress(
                                    id = entity.id,
                                    status = DownloadStatus.DOWNLOADING.name,
                                    progress = p,
                                    downloadedBytes = downloaded,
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
            singlePart.renameTo(targetFile).also { moved ->
                if (!moved) {
                    singlePart.copyTo(targetFile, overwrite = true)
                    singlePart.delete()
                }
            }
        }

        finalizeDownload(entity, targetFile)
    }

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
        val targetFile = vaultStorage.createTargetFile(entity.id, entity.title, ext)
        val finalMime = if (playlist.isFmp4) "video/mp4" else "video/mp2t"

        // Download EXT-X-MAP init segment for fMP4 HLS streams
        val initFile = if (playlist.initMapUrl != null) File(workDir, "init.mp4") else null
        if (initFile != null && !initFile.exists()) {
            val initBytes = fetchBytesWithRetry(playlist.initMapUrl!!, headers)
            val decryptedInit = if (playlist.initKeyMethod == "AES-128" && playlist.initKeyUri != null) {
                decryptAes128(initBytes, playlist.initKeyUri, playlist.initKeyIvHex, 0L, headers)
            } else initBytes
            initFile.writeBytes(decryptedInit)
        }

        val totalSegments = playlist.segments.size
        val completedSegments = AtomicInteger(0)
        val totalDownloadedBytes = AtomicLong(0L)
        val lastEmitTime = AtomicLong(System.currentTimeMillis())
        val lastEmitBytes = AtomicLong(0L)
        val emaSpeed = AtomicLong(0L)

        // Check previously completed segments for resume
        playlist.segments.forEach { seg ->
            val segFile = File(workDir, "seg_${String.format("%06d", seg.index)}.bin")
            if (segFile.exists() && segFile.length() > 0L) {
                completedSegments.incrementAndGet()
                totalDownloadedBytes.addAndGet(segFile.length())
            }
        }
        lastEmitBytes.set(totalDownloadedBytes.get())

        val semaphore = Semaphore(4)
        coroutineScope {
            val jobs = playlist.segments.map { seg ->
                async(Dispatchers.IO) {
                    if (pauseFlag.get() || cancelFlag.get()) return@async
                    val segFile = File(workDir, "seg_${String.format("%06d", seg.index)}.bin")
                    if (segFile.exists() && segFile.length() > 0L) return@async

                    semaphore.withPermit {
                        if (pauseFlag.get() || cancelFlag.get()) return@withPermit
                        val rawBytes = fetchBytesWithRetry(seg.url, headers)
                        val finalBytes = if (seg.keyMethod == "AES-128" && !seg.keyUri.isNullOrBlank()) {
                            decryptAes128(rawBytes, seg.keyUri, seg.keyIvHex, seg.mediaSequence, headers)
                        } else {
                            rawBytes
                        }
                        val tmp = File(workDir, "seg_${String.format("%06d", seg.index)}.tmp")
                        tmp.writeBytes(finalBytes)
                        tmp.renameTo(segFile)

                        val done = completedSegments.incrementAndGet()
                        val bytes = totalDownloadedBytes.addAndGet(finalBytes.size.toLong())
                        val now = System.currentTimeMillis()
                        val elapsed = now - lastEmitTime.get()
                        if (elapsed >= 350L || done == totalSegments) {
                            val inst = if (elapsed > 0) ((bytes - lastEmitBytes.get()).coerceAtLeast(0L) * 1000L) / elapsed else 0L
                            val prev = emaSpeed.get()
                            emaSpeed.set(if (prev == 0L) inst else (prev * 3 + inst) / 4)
                            lastEmitTime.set(now)
                            lastEmitBytes.set(bytes)
                            val frac = (done.toFloat() / totalSegments.toFloat()).coerceIn(0f, 0.98f)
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
                    }
                }
            }
            jobs.awaitAll()
        }

        if (pauseFlag.get() || cancelFlag.get()) {
            throw CancellationException("Paused or canceled")
        }

        // Assemble decrypted segments into a single local playable file inside Vault
        downloadDao.updateProgress(
            id = entity.id,
            status = DownloadStatus.MERGING.name,
            progress = 0.98f,
            downloadedBytes = totalDownloadedBytes.get(),
            totalBytes = totalDownloadedBytes.get(),
            speed = 0L
        )

        FileOutputStream(targetFile).use { out ->
            val buf = ByteArray(64 * 1024)
            if (initFile != null && initFile.exists()) {
                FileInputStream(initFile).use { inp ->
                    while (true) {
                        val r = inp.read(buf)
                        if (r == -1) break
                        out.write(buf, 0, r)
                    }
                }
            }
            for (seg in playlist.segments) {
                val segFile = File(workDir, "seg_${String.format("%06d", seg.index)}.bin")
                if (!segFile.exists()) error("Missing HLS segment #${seg.index}")
                FileInputStream(segFile).use { inp ->
                    while (true) {
                        val r = inp.read(buf)
                        if (r == -1) break
                        out.write(buf, 0, r)
                    }
                }
            }
        }

        val updatedEntity = entity.copy(
            extension = ext,
            mimeType = finalMime,
            fileName = "${entity.title}.$ext",
            durationMs = if (entity.durationMs > 0L) entity.durationMs else playlist.totalDurationMs
        )
        downloadDao.upsert(updatedEntity)
        finalizeDownload(updatedEntity, targetFile)
    }

    private suspend fun finalizeDownload(entity: DownloadEntity, targetFile: File) {
        vaultStorage.cleanupTemp(entity.id)
        val isAudio = entity.mimeType.startsWith("audio/")
        val (thumbPath, detectedDuration) = vaultStorage.extractMetadataAndThumbnail(
            downloadId = entity.id,
            mediaFile = targetFile,
            isAudio = isAudio
        )
        val finalDuration = if (detectedDuration > 0L) detectedDuration else entity.durationMs
        downloadDao.markCompleted(
            id = entity.id,
            localPath = targetFile.absolutePath,
            thumbnailPath = thumbPath,
            finalSize = targetFile.length(),
            durationMs = finalDuration
        )
    }

    private fun fetchBytesWithRetry(url: String, headers: Map<String, String>, retries: Int = 3): ByteArray {
        var lastError: Exception? = null
        repeat(retries) {
            try {
                val req = Request.Builder()
                    .url(url)
                    .get()
                    .apply { MediaHttpClient.applyHeaders(this, headers) }
                    .build()
                MediaHttpClient.client.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) error("HTTP ${resp.code} fetching segment")
                    return resp.body?.bytes() ?: error("Empty segment body")
                }
            } catch (e: Exception) {
                lastError = e
                Thread.sleep(300L * (it + 1))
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
