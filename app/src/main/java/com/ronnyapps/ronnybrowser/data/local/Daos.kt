package com.ronnyapps.ronnybrowser.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface BookmarkDao {
    @Query("SELECT * FROM bookmarks ORDER BY sortOrder ASC, createdAt DESC")
    fun observeAll(): Flow<List<BookmarkEntity>>

    @Query("SELECT * FROM bookmarks WHERE isSpeedDial = 1 ORDER BY sortOrder ASC, createdAt ASC")
    fun observeSpeedDial(): Flow<List<BookmarkEntity>>

    @Query("SELECT DISTINCT folder FROM bookmarks ORDER BY folder ASC")
    fun observeFolders(): Flow<List<String>>

    @Query("SELECT * FROM bookmarks WHERE url = :url LIMIT 1")
    suspend fun getByUrl(url: String): BookmarkEntity?

    @Query("SELECT * FROM bookmarks WHERE url = :url LIMIT 1")
    fun observeByUrl(url: String): Flow<BookmarkEntity?>

    @Query("SELECT * FROM bookmarks WHERE title LIKE '%' || :query || '%' OR url LIKE '%' || :query || '%' ORDER BY isSpeedDial DESC, createdAt DESC LIMIT 10")
    suspend fun search(query: String): List<BookmarkEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(bookmark: BookmarkEntity): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAll(bookmarks: List<BookmarkEntity>)

    @Update
    suspend fun update(bookmark: BookmarkEntity)

    @Delete
    suspend fun delete(bookmark: BookmarkEntity)

    @Query("DELETE FROM bookmarks WHERE url = :url")
    suspend fun deleteByUrl(url: String)

    @Query("SELECT COUNT(*) FROM bookmarks")
    suspend fun count(): Int
}

data class FrequentlyVisitedSite(
    val url: String,
    val title: String,
    val visitCount: Int,
    val lastVisited: Long
)

@Dao
interface HistoryDao {
    @Query("SELECT * FROM history ORDER BY visitedAt DESC LIMIT 500")
    fun observeAll(): Flow<List<HistoryEntity>>

    @Query(
        """
        SELECT url, title, COUNT(*) AS visitCount, MAX(visitedAt) AS lastVisited
        FROM history
        WHERE url LIKE 'http%'
        GROUP BY url
        ORDER BY visitCount DESC, lastVisited DESC
        LIMIT 16
        """
    )
    fun observeFrequentlyVisited(): Flow<List<FrequentlyVisitedSite>>

    @Query("SELECT * FROM history WHERE title LIKE '%' || :query || '%' OR url LIKE '%' || :query || '%' GROUP BY url ORDER BY MAX(visitedAt) DESC LIMIT 10")
    suspend fun searchUnique(query: String): List<HistoryEntity>

    @Insert
    suspend fun insert(entry: HistoryEntity)

    @Delete
    suspend fun delete(entry: HistoryEntity)

    @Query("DELETE FROM history WHERE visitedAt >= :sinceTimestamp")
    suspend fun deleteSince(sinceTimestamp: Long)

    @Query("DELETE FROM history")
    suspend fun clearAll()
}

@Dao
interface TabDao {
    @Query("SELECT * FROM tabs WHERE isIncognito = 0 ORDER BY sortOrder ASC, lastAccessedAt ASC")
    suspend fun getNormalTabs(): List<TabEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(tabs: List<TabEntity>)

    @Query("DELETE FROM tabs")
    suspend fun clearAll()
}

@Dao
interface VaultFolderDao {
    @Query("SELECT * FROM vault_folders ORDER BY sortOrder ASC, name ASC")
    fun observeAll(): Flow<List<VaultFolderEntity>>

    @Query("SELECT * FROM vault_folders ORDER BY sortOrder ASC, name ASC")
    suspend fun getAll(): List<VaultFolderEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(folder: VaultFolderEntity): Long

    @Update
    suspend fun update(folder: VaultFolderEntity)

    @Delete
    suspend fun delete(folder: VaultFolderEntity)

    @Query("SELECT COUNT(*) FROM vault_folders")
    suspend fun count(): Int
}

@Dao
interface DownloadDao {
    @Query("SELECT * FROM downloads ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<DownloadEntity>>

    @Query("SELECT * FROM downloads WHERE status = 'COMPLETED' ORDER BY createdAt DESC")
    fun observeCompleted(): Flow<List<DownloadEntity>>

    @Query("SELECT * FROM downloads WHERE status IN ('QUEUED', 'DOWNLOADING', 'PAUSED', 'MERGING', 'FAILED') ORDER BY createdAt DESC")
    fun observeQueue(): Flow<List<DownloadEntity>>

    @Query("SELECT * FROM downloads WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): DownloadEntity?

    @Query("SELECT * FROM downloads WHERE status IN ('DOWNLOADING', 'MERGING', 'QUEUED')")
    suspend fun getInProgress(): List<DownloadEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(download: DownloadEntity)

    @Update
    suspend fun update(download: DownloadEntity)

    @Query("UPDATE downloads SET folderId = :targetFolderId, updatedAt = :now WHERE id IN (:ids)")
    suspend fun moveToFolder(ids: List<String>, targetFolderId: Long?, now: Long = System.currentTimeMillis())

    @Query("UPDATE downloads SET folderId = NULL, updatedAt = :now WHERE folderId = :folderId")
    suspend fun unfileFolder(folderId: Long, now: Long = System.currentTimeMillis())

    @Query("UPDATE downloads SET title = :title, updatedAt = :now WHERE id = :id")
    suspend fun renameTitle(id: String, title: String, now: Long = System.currentTimeMillis())

    @Query("UPDATE downloads SET status = :status, progress = :progress, downloadedBytes = :downloadedBytes, totalBytes = :totalBytes, speedBytesPerSec = :speed, errorMessage = :error, updatedAt = :now WHERE id = :id")
    suspend fun updateProgress(
        id: String,
        status: String,
        progress: Float,
        downloadedBytes: Long,
        totalBytes: Long,
        speed: Long,
        error: String? = null,
        now: Long = System.currentTimeMillis()
    )

    @Query("UPDATE downloads SET status = 'COMPLETED', progress = 1.0, downloadedBytes = :finalSize, totalBytes = :finalSize, speedBytesPerSec = 0, localPath = :localPath, thumbnailPath = :thumbnailPath, durationMs = :durationMs, errorMessage = NULL, updatedAt = :now WHERE id = :id")
    suspend fun markCompleted(
        id: String,
        localPath: String,
        thumbnailPath: String?,
        finalSize: Long,
        durationMs: Long,
        now: Long = System.currentTimeMillis()
    )

    @Query("UPDATE downloads SET thumbnailPath = :thumbnailPath, updatedAt = :now WHERE id = :id")
    suspend fun updateThumbnail(id: String, thumbnailPath: String?, now: Long = System.currentTimeMillis())

    @Query("UPDATE downloads SET localPath = :localPath, totalBytes = :totalBytes, updatedAt = :now WHERE id = :id")
    suspend fun updateTargetMeta(id: String, localPath: String, totalBytes: Long, now: Long = System.currentTimeMillis())

    @Query("UPDATE downloads SET extension = :extension, mimeType = :mimeType, fileName = :fileName, localPath = :localPath, durationMs = :durationMs, updatedAt = :now WHERE id = :id")
    suspend fun updateStreamMeta(
        id: String,
        extension: String,
        mimeType: String,
        fileName: String,
        localPath: String,
        durationMs: Long,
        now: Long = System.currentTimeMillis()
    )

    @Query("UPDATE downloads SET fileSha256 = :sha256, updatedAt = :now WHERE id = :id")
    suspend fun updateFileSha256(id: String, sha256: String, now: Long = System.currentTimeMillis())

    @Query("DELETE FROM downloads WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM downloads WHERE id IN (:ids)")
    suspend fun deleteByIds(ids: List<String>)
}

@Dao
interface DownloadChunkDao {
    @Query("SELECT * FROM download_chunks WHERE downloadId = :downloadId ORDER BY chunkIndex ASC")
    suspend fun getForDownload(downloadId: String): List<DownloadChunkEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(chunk: DownloadChunkEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(chunks: List<DownloadChunkEntity>)

    @Query("DELETE FROM download_chunks WHERE downloadId = :downloadId")
    suspend fun deleteForDownload(downloadId: String)

    @Query("DELETE FROM download_chunks WHERE downloadId IN (:downloadIds)")
    suspend fun deleteForDownloads(downloadIds: List<String>)
}

@Dao
interface TagDao {
    @Query("SELECT * FROM tags ORDER BY name ASC")
    fun observeAllTags(): Flow<List<TagEntity>>

    @Query("SELECT * FROM tags WHERE name = :name COLLATE NOCASE LIMIT 1")
    suspend fun getByNameInsensitive(name: String): TagEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertTag(tag: TagEntity): Long

    @Update
    suspend fun updateTag(tag: TagEntity)

    @Delete
    suspend fun deleteTag(tag: TagEntity)

    @androidx.room.Transaction
    @Query("SELECT * FROM downloads ORDER BY createdAt DESC")
    fun observeAllWithTags(): Flow<List<DownloadWithTags>>

    @androidx.room.Transaction
    @Query("SELECT * FROM downloads WHERE status = 'COMPLETED' ORDER BY createdAt DESC")
    fun observeCompletedWithTags(): Flow<List<DownloadWithTags>>

    @Query("SELECT * FROM download_tag_cross_ref")
    fun observeAllCrossRefs(): Flow<List<DownloadTagCrossRef>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertCrossRefs(refs: List<DownloadTagCrossRef>)

    @Query("DELETE FROM download_tag_cross_ref WHERE downloadId IN (:downloadIds) AND tagId = :tagId")
    suspend fun deleteTagFromDownloads(downloadIds: List<String>, tagId: Long)

    @androidx.room.Transaction
    suspend fun applyBulkTagChanges(
        downloadIds: List<String>,
        addTagIds: Set<Long>,
        removeTagIds: Set<Long>
    ) {
        if (downloadIds.isEmpty()) return
        removeTagIds.forEach { tagId ->
            deleteTagFromDownloads(downloadIds, tagId)
        }
        if (addTagIds.isNotEmpty()) {
            val refs = buildList(downloadIds.size * addTagIds.size) {
                downloadIds.forEach { dlId ->
                    addTagIds.forEach { tagId ->
                        add(DownloadTagCrossRef(downloadId = dlId, tagId = tagId))
                    }
                }
            }
            insertCrossRefs(refs)
        }
    }

    @androidx.room.Transaction
    suspend fun createOrGetTag(name: String, colorHex: String?): TagEntity {
        val clean = name.trim()
        val existing = getByNameInsensitive(clean)
        if (existing != null) return existing
        val newId = insertTag(TagEntity(name = clean, colorHex = colorHex))
        return TagEntity(id = newId, name = clean, colorHex = colorHex)
    }
}

@Dao
interface VideoMarkerDao {
    @Query("SELECT * FROM video_markers WHERE videoId = :videoId ORDER BY timestampMs ASC, id ASC")
    fun observeForVideo(videoId: String): Flow<List<VideoMarkerEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(marker: VideoMarkerEntity): Long

    @Update
    suspend fun update(marker: VideoMarkerEntity)

    @Delete
    suspend fun delete(marker: VideoMarkerEntity)

    @Query("DELETE FROM video_markers WHERE videoId = :videoId")
    suspend fun deleteForVideo(videoId: String)

    @Query("DELETE FROM video_markers WHERE videoId IN (:videoIds)")
    suspend fun deleteForVideos(videoIds: List<String>)
}

@Dao
interface DownloadSourceLedgerDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entry: DownloadSourceLedgerEntity)

    @Query("SELECT * FROM download_source_ledger WHERE fileSha256 = :sha256 LIMIT 1")
    suspend fun getBySha256(sha256: String): DownloadSourceLedgerEntity?

    @Query("SELECT COUNT(*) FROM download_source_ledger")
    suspend fun count(): Int

    @Query("DELETE FROM download_source_ledger")
    suspend fun clearAll()
}
