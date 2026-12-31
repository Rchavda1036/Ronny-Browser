package com.ronnyapps.ronnybrowser.download

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import com.ronnyapps.ronnybrowser.core.SmartUrlUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream

data class PublicDownloadItem(
    val name: String,
    val sizeBytes: Long,
    val dateModifiedMs: Long,
    val uriString: String,
    val mimeType: String
)

class VaultStorage(private val context: Context) {

    val vaultDir: File by lazy {
        File(context.filesDir, "vault").also { ensureGuard(it) }
    }

    val thumbsDir: File by lazy {
        File(vaultDir, ".thumbs").also { ensureGuard(it) }
    }

    val tempDir: File by lazy {
        File(vaultDir, ".tmp").also { ensureGuard(it) }
    }

    val tabThumbsDir: File by lazy {
        File(context.filesDir, "tab_thumbs").also { ensureGuard(it) }
    }

    private fun ensureGuard(dir: File) {
        if (!dir.exists()) dir.mkdirs()
        val nomedia = File(dir, ".nomedia")
        if (!nomedia.exists()) {
            runCatching { nomedia.createNewFile() }
        }
    }

    fun ensureInitialized() {
        ensureGuard(vaultDir)
        ensureGuard(thumbsDir)
        ensureGuard(tempDir)
        ensureGuard(tabThumbsDir)
    }

    fun createTargetFile(id: String, desiredFileName: String, extension: String): File {
        ensureInitialized()
        val cleanExt = extension.lowercase().trimStart('.').ifBlank { "mp4" }
        val base = SmartUrlUtils.sanitizeFileName(desiredFileName.substringBeforeLast('.'), "video")
        val fileName = "${base}_${id.take(6)}.$cleanExt"
        return File(vaultDir, fileName)
    }

    fun tempWorkDir(id: String): File {
        ensureInitialized()
        return File(tempDir, id).also { if (!it.exists()) it.mkdirs() }
    }

    fun cleanupTemp(id: String) {
        runCatching { File(tempDir, id).deleteRecursively() }
    }

    fun clearAllTemp() {
        runCatching {
            tempDir.listFiles()?.forEach { it.deleteRecursively() }
        }
    }

    fun deleteFileAndThumb(localPath: String, thumbnailPath: String?) {
        if (localPath.isNotBlank()) {
            runCatching { File(localPath).delete() }
        }
        if (!thumbnailPath.isNullOrBlank()) {
            runCatching { File(thumbnailPath).delete() }
        }
    }

    suspend fun extractMetadataAndThumbnail(
        downloadId: String,
        mediaFile: File,
        isAudio: Boolean
    ): Pair<String?, Long> = withContext(Dispatchers.IO) {
        if (!mediaFile.exists() || mediaFile.length() == 0L) return@withContext (null to 0L)
        var durationMs = 0L
        var thumbPath: String? = null
        val retriever = MediaMetadataRetriever()
        try {
            retriever.setDataSource(mediaFile.absolutePath)
            durationMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                ?.toLongOrNull() ?: 0L

            if (!isAudio) {
                val seekUs = if (durationMs > 3000L) 2_000_000L else 0L
                val frame = retriever.getFrameAtTime(seekUs, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                    ?: retriever.frameAtTime
                if (frame != null) {
                    val scaled = scaleBitmap(frame, 480)
                    val outFile = File(thumbsDir, "$downloadId.jpg")
                    FileOutputStream(outFile).use { fos ->
                        scaled.compress(Bitmap.CompressFormat.JPEG, 82, fos)
                    }
                    thumbPath = outFile.absolutePath
                    if (scaled !== frame) scaled.recycle()
                    frame.recycle()
                }
            }
        } catch (_: Exception) {
            // Gracefully handle TS/unindexed streams where MediaMetadataRetriever may fail
        } finally {
            runCatching { retriever.release() }
        }
        thumbPath to durationMs
    }

    suspend fun extractDurationMs(mediaFile: File): Long = withContext(Dispatchers.IO) {
        if (!mediaFile.exists() || mediaFile.length() == 0L) return@withContext 0L
        val retriever = MediaMetadataRetriever()
        try {
            retriever.setDataSource(mediaFile.absolutePath)
            retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
        } catch (_: Exception) {
            0L
        } finally {
            runCatching { retriever.release() }
        }
    }

    suspend fun extractFrameAtTime(mediaPath: String, timeMs: Long, maxWidth: Int = 640): Bitmap? =
        withContext(Dispatchers.IO) {
            val file = File(mediaPath)
            if (!file.exists() || file.length() == 0L) return@withContext null
            val retriever = MediaMetadataRetriever()
            try {
                retriever.setDataSource(file.absolutePath)
                val frame = retriever.getFrameAtTime(
                    timeMs.coerceAtLeast(0L) * 1000L,
                    MediaMetadataRetriever.OPTION_CLOSEST_SYNC
                ) ?: retriever.frameAtTime
                if (frame != null) {
                    val scaled = scaleBitmap(frame, maxWidth)
                    if (scaled !== frame) frame.recycle()
                    scaled
                } else null
            } catch (_: Exception) {
                null
            } finally {
                runCatching { retriever.release() }
            }
        }

    suspend fun saveCustomThumbnail(
        downloadId: String,
        mediaPath: String,
        timeMs: Long,
        previousThumbPath: String?
    ): String? = withContext(Dispatchers.IO) {
        ensureInitialized()
        val frame = extractFrameAtTime(mediaPath, timeMs, maxWidth = 640) ?: return@withContext null
        try {
            val outFile = File(thumbsDir, "${downloadId}_${System.currentTimeMillis()}.jpg")
            FileOutputStream(outFile).use { fos ->
                frame.compress(Bitmap.CompressFormat.JPEG, 88, fos)
            }
            if (!previousThumbPath.isNullOrBlank() && previousThumbPath != outFile.absolutePath) {
                runCatching { File(previousThumbPath).delete() }
            }
            outFile.absolutePath
        } catch (_: Exception) {
            null
        } finally {
            frame.recycle()
        }
    }

    private fun scaleBitmap(src: Bitmap, maxWidth: Int): Bitmap {
        if (src.width <= maxWidth) return src
        val ratio = maxWidth.toFloat() / src.width.toFloat()
        val height = (src.height * ratio).toInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(src, maxWidth, height, true)
    }

    suspend fun computeVaultUsageBytes(): Long = withContext(Dispatchers.IO) {
        ensureInitialized()
        folderSize(vaultDir)
    }

    suspend fun computeTempUsageBytes(): Long = withContext(Dispatchers.IO) {
        ensureInitialized()
        folderSize(tempDir)
    }

    private fun folderSize(dir: File): Long {
        if (!dir.exists()) return 0L
        var total = 0L
        dir.walkTopDown().forEach { f ->
            if (f.isFile && f.name != ".nomedia") total += f.length()
        }
        return total
    }

    /**
     * Intentionally exports a private Vault file to Android's public Downloads/RonnyBrowser directory
     * via MediaStore so it becomes visible in Gallery / Files ONLY when the user explicitly exports it.
     */
    suspend fun exportToPublicDownloads(
        sourceFile: File,
        displayTitle: String,
        extension: String,
        mimeType: String,
        deleteSourceAfterExport: Boolean = false
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            require(sourceFile.exists()) { "Source file no longer exists in Vault." }
            val cleanExt = extension.lowercase().trimStart('.').ifBlank { "mp4" }
            val cleanName = SmartUrlUtils.sanitizeFileName(displayTitle.substringBeforeLast('.'), "RonnyVideo")
            val finalDisplayName = "$cleanName.$cleanExt"

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues().apply {
                    put(MediaStore.Downloads.DISPLAY_NAME, finalDisplayName)
                    put(MediaStore.Downloads.MIME_TYPE, mimeType.ifBlank { "video/mp4" })
                    put(MediaStore.Downloads.RELATIVE_PATH, "${Environment.DIRECTORY_DOWNLOADS}/RonnyBrowser")
                    put(MediaStore.Downloads.IS_PENDING, 1)
                }
                val resolver = context.contentResolver
                val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                    ?: error("Could not create MediaStore entry.")
                try {
                    resolver.openOutputStream(uri)?.use { out ->
                        FileInputStream(sourceFile).use { input ->
                            input.copyTo(out, bufferSize = 64 * 1024)
                        }
                    } ?: error("Failed to open output stream.")
                    values.clear()
                    values.put(MediaStore.Downloads.IS_PENDING, 0)
                    resolver.update(uri, values, null, null)
                } catch (e: Exception) {
                    resolver.delete(uri, null, null)
                    throw e
                }
                if (deleteSourceAfterExport) {
                    sourceFile.delete()
                }
                "Downloads/RonnyBrowser/$finalDisplayName"
            } else {
                @Suppress("DEPRECATION")
                val pubDir = File(
                    Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS),
                    "RonnyBrowser"
                ).also { if (!it.exists()) it.mkdirs() }
                var dest = File(pubDir, finalDisplayName)
                var suffix = 1
                while (dest.exists()) {
                    dest = File(pubDir, "${cleanName}_$suffix.$cleanExt")
                    suffix++
                }
                FileInputStream(sourceFile).use { input ->
                    FileOutputStream(dest).use { out ->
                        input.copyTo(out, bufferSize = 64 * 1024)
                    }
                }
                if (deleteSourceAfterExport) {
                    sourceFile.delete()
                }
                dest.absolutePath
            }
        }
    }

    suspend fun listExportedPublicDownloads(): List<PublicDownloadItem> = withContext(Dispatchers.IO) {
        val items = mutableListOf<PublicDownloadItem>()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val projection = arrayOf(
                MediaStore.Downloads._ID,
                MediaStore.Downloads.DISPLAY_NAME,
                MediaStore.Downloads.SIZE,
                MediaStore.Downloads.DATE_MODIFIED,
                MediaStore.Downloads.MIME_TYPE,
                MediaStore.Downloads.RELATIVE_PATH
            )
            runCatching {
                context.contentResolver.query(
                    MediaStore.Downloads.EXTERNAL_CONTENT_URI,
                    projection,
                    "${MediaStore.Downloads.RELATIVE_PATH} LIKE ?",
                    arrayOf("%RonnyBrowser%"),
                    "${MediaStore.Downloads.DATE_MODIFIED} DESC"
                )?.use { cursor ->
                    val idCol = cursor.getColumnIndexOrThrow(MediaStore.Downloads._ID)
                    val nameCol = cursor.getColumnIndexOrThrow(MediaStore.Downloads.DISPLAY_NAME)
                    val sizeCol = cursor.getColumnIndexOrThrow(MediaStore.Downloads.SIZE)
                    val dateCol = cursor.getColumnIndexOrThrow(MediaStore.Downloads.DATE_MODIFIED)
                    val mimeCol = cursor.getColumnIndexOrThrow(MediaStore.Downloads.MIME_TYPE)
                    while (cursor.moveToNext()) {
                        val id = cursor.getLong(idCol)
                        val uri = android.content.ContentUris.withAppendedId(
                            MediaStore.Downloads.EXTERNAL_CONTENT_URI,
                            id
                        )
                        items.add(
                            PublicDownloadItem(
                                name = cursor.getString(nameCol) ?: "Video",
                                sizeBytes = cursor.getLong(sizeCol),
                                dateModifiedMs = cursor.getLong(dateCol) * 1000L,
                                uriString = uri.toString(),
                                mimeType = cursor.getString(mimeCol) ?: "video/mp4"
                            )
                        )
                    }
                }
            }
        } else {
            @Suppress("DEPRECATION")
            val pubDir = File(
                Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS),
                "RonnyBrowser"
            )
            pubDir.listFiles()?.filter { it.isFile }?.sortedByDescending { it.lastModified() }?.forEach { f ->
                items.add(
                    PublicDownloadItem(
                        name = f.name,
                        sizeBytes = f.length(),
                        dateModifiedMs = f.lastModified(),
                        uriString = android.net.Uri.fromFile(f).toString(),
                        mimeType = "video/mp4"
                    )
                )
            }
        }
        items
    }
}
