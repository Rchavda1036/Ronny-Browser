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
    val sourcePageUrl: String? = null,
    val downloadUrl: String = "",
    val fileSha256: String? = null,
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

    val effectiveSourcePageUrl: String?
        get() = sourcePageUrl?.takeIf { it.isNotBlank() } ?: pageUrl.takeIf { it.isNotBlank() }

    val effectiveDownloadUrl: String?
        get() = downloadUrl.takeIf { it.isNotBlank() } ?: sourceUrl.takeIf { it.isNotBlank() }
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

@androidx.room.Entity(
    tableName = "tags",
    indices = [Index(value = ["name"], unique = true)]
)
data class TagEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    @androidx.room.ColumnInfo(collate = androidx.room.ColumnInfo.NOCASE) val name: String,
    val colorHex: String? = null,
    val createdAt: Long = System.currentTimeMillis()
)

@androidx.room.Entity(
    tableName = "download_tag_cross_ref",
    primaryKeys = ["downloadId", "tagId"],
    indices = [Index(value = ["tagId"]), Index(value = ["downloadId"])],
    foreignKeys = [
        androidx.room.ForeignKey(
            entity = DownloadEntity::class,
            parentColumns = ["id"],
            childColumns = ["downloadId"],
            onDelete = androidx.room.ForeignKey.CASCADE
        ),
        androidx.room.ForeignKey(
            entity = TagEntity::class,
            parentColumns = ["id"],
            childColumns = ["tagId"],
            onDelete = androidx.room.ForeignKey.CASCADE
        )
    ]
)
data class DownloadTagCrossRef(
    val downloadId: String,
    val tagId: Long
)

data class DownloadWithTags(
    @androidx.room.Embedded val download: DownloadEntity,
    @androidx.room.Relation(
        parentColumn = "id",
        entityColumn = "id",
        associateBy = androidx.room.Junction(
            value = DownloadTagCrossRef::class,
            parentColumn = "downloadId",
            entityColumn = "tagId"
        )
    )
    val tags: List<TagEntity>
)

@Entity(tableName = "download_source_ledger")
data class DownloadSourceLedgerEntity(
    @PrimaryKey val fileSha256: String,
    val sourcePageUrl: String?,
    val downloadUrl: String?,
    val originalFileName: String,
    val savedAt: Long = System.currentTimeMillis()
)
