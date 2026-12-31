package com.ronnyapps.ronnybrowser.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "bookmarks",
    indices = [Index(value = ["url"]), Index(value = ["folder"])]
)
data class BookmarkEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val url: String,
    val folder: String = "General",
    val faviconColor: Long = 0xFF38BDF8L,
    val isSpeedDial: Boolean = false,
    val sortOrder: Int = 0,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "history",
    indices = [Index(value = ["visitedAt"]), Index(value = ["url"])]
)
data class HistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val url: String,
    val visitedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "tabs",
    indices = [Index(value = ["sortOrder"])]
)
data class TabEntity(
    @PrimaryKey val id: String,
    val title: String,
    val url: String,
    val isIncognito: Boolean = false,
    val isActive: Boolean = false,
    val sortOrder: Int = 0,
    val lastAccessedAt: Long = System.currentTimeMillis(),
    val thumbnailPath: String? = null
)

@Entity(tableName = "vault_folders")
data class VaultFolderEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val sortOrder: Int = 0,
    val createdAt: Long = System.currentTimeMillis()
)

enum class DownloadStatus {
    QUEUED,
    DOWNLOADING,
    PAUSED,
    MERGING,
    COMPLETED,
    FAILED,
    CANCELED
}

@Entity(
    tableName = "downloads",
    indices = [Index(value = ["status"]), Index(value = ["folderId"]), Index(value = ["createdAt"])]
)
data class DownloadEntity(
    @PrimaryKey val id: String,
    val title: String,
    val fileName: String,
    val sourceUrl: String,
    val pageUrl: String = "",
    val headersJson: String = "{}",
    val mimeType: String = "video/mp4",
    val extension: String = "mp4",
    val isHls: Boolean = false,
    val isDash: Boolean = false,
    val qualityLabel: String = "",
    val folderId: Long? = null,
    val status: String = DownloadStatus.QUEUED.name,
    val progress: Float = 0f,
    val downloadedBytes: Long = 0L,
    val totalBytes: Long = 0L,
    val speedBytesPerSec: Long = 0L,
    val durationMs: Long = 0L,
    val localPath: String = "",
    val thumbnailPath: String? = null,
    val errorMessage: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
) {
    val downloadStatus: DownloadStatus
        get() = try {
            DownloadStatus.valueOf(status)
        } catch (_: Exception) {
            DownloadStatus.FAILED
        }
}

@Entity(
    tableName = "video_markers",
    indices = [Index(value = ["videoId"]), Index(value = ["timestampMs"])]
)
data class VideoMarkerEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val videoId: String,
    val timestampMs: Long,
    val noteText: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "download_chunks",
    indices = [
        Index(value = ["downloadId"]),
        Index(value = ["downloadId", "chunkIndex"], unique = true)
    ]
)
data class DownloadChunkEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val downloadId: String,
    val chunkIndex: Int,
    val startByte: Long,
    val currentByte: Long,
    val endByte: Long
)
