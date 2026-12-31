package com.ronnyapps.ronnybrowser.data.repository

import com.ronnyapps.ronnybrowser.core.SmartUrlUtils
import com.ronnyapps.ronnybrowser.data.local.BookmarkDao
import com.ronnyapps.ronnybrowser.data.local.BookmarkEntity
import com.ronnyapps.ronnybrowser.data.local.FrequentlyVisitedSite
import com.ronnyapps.ronnybrowser.data.local.HistoryDao
import com.ronnyapps.ronnybrowser.data.local.HistoryEntity
import com.ronnyapps.ronnybrowser.data.local.TabDao
import com.ronnyapps.ronnybrowser.data.local.TabEntity
import kotlinx.coroutines.flow.Flow

data class OmniboxSuggestion(
    val title: String,
    val url: String,
    val isBookmark: Boolean
)

class BrowserRepository(
    private val bookmarkDao: BookmarkDao,
    private val historyDao: HistoryDao,
    private val tabDao: TabDao
) {
    val bookmarks: Flow<List<BookmarkEntity>> = bookmarkDao.observeAll()
    val speedDial: Flow<List<BookmarkEntity>> = bookmarkDao.observeSpeedDial()
    val bookmarkFolders: Flow<List<String>> = bookmarkDao.observeFolders()
    val history: Flow<List<HistoryEntity>> = historyDao.observeAll()
    val frequentlyVisited: Flow<List<FrequentlyVisitedSite>> = historyDao.observeFrequentlyVisited()

    fun observeIsBookmarked(url: String): Flow<BookmarkEntity?> = bookmarkDao.observeByUrl(url)

    suspend fun getBookmarkByUrl(url: String): BookmarkEntity? = bookmarkDao.getByUrl(url)

    suspend fun saveBookmark(
        id: Long = 0,
        title: String,
        url: String,
        folder: String,
        isSpeedDial: Boolean
    ): Long {
        val cleanUrl = SmartUrlUtils.resolveInput(url)
        val cleanTitle = title.trim().ifBlank { SmartUrlUtils.extractDisplayUrl(cleanUrl).ifBlank { cleanUrl } }
        val cleanFolder = folder.trim().ifBlank { "General" }
        val entity = BookmarkEntity(
            id = id,
            title = cleanTitle,
            url = cleanUrl,
            folder = cleanFolder,
            faviconColor = SmartUrlUtils.colorForHost(SmartUrlUtils.extractHost(cleanUrl).ifBlank { cleanTitle }),
            isSpeedDial = isSpeedDial,
            sortOrder = 99
        )
        return bookmarkDao.insert(entity)
    }

    suspend fun updateBookmark(bookmark: BookmarkEntity) = bookmarkDao.update(bookmark)
    suspend fun deleteBookmark(bookmark: BookmarkEntity) = bookmarkDao.delete(bookmark)
    suspend fun removeBookmarkByUrl(url: String) = bookmarkDao.deleteByUrl(url)

    suspend fun recordHistory(title: String, url: String) {
        if (SmartUrlUtils.isHomeUrl(url)) return
        if (url.startsWith("data:") || url.startsWith("javascript:") || url.startsWith("blob:")) return
        historyDao.insert(
            HistoryEntity(
                title = title.ifBlank { SmartUrlUtils.extractDisplayUrl(url) },
                url = url,
                visitedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun deleteHistoryEntry(entry: HistoryEntity) = historyDao.delete(entry)
    suspend fun clearHistorySince(sinceMs: Long) = historyDao.deleteSince(sinceMs)
    suspend fun clearAllHistory() = historyDao.clearAll()

    suspend fun getSuggestions(query: String): List<OmniboxSuggestion> {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return emptyList()
        val bm = bookmarkDao.search(trimmed).map {
            OmniboxSuggestion(it.title, it.url, isBookmark = true)
        }
        val bmUrls = bm.map { it.url }.toSet()
        val hist = historyDao.searchUnique(trimmed)
            .filter { it.url !in bmUrls }
            .map { OmniboxSuggestion(it.title, it.url, isBookmark = false) }
        return (bm + hist).take(8)
    }

    suspend fun loadSavedTabs(): List<TabEntity> = tabDao.getNormalTabs()

    suspend fun persistNormalTabs(tabs: List<TabEntity>) {
        val normal = tabs.filter { !it.isIncognito }
        tabDao.clearAll()
        if (normal.isNotEmpty()) {
            tabDao.upsertAll(normal)
        }
    }
}
