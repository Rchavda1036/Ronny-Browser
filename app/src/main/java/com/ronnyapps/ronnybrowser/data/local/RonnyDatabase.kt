package com.ronnyapps.ronnybrowser.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Database(
    entities = [
        BookmarkEntity::class,
        HistoryEntity::class,
        TabEntity::class,
        VaultFolderEntity::class,
        DownloadEntity::class,
        DownloadChunkEntity::class,
        TagEntity::class,
        DownloadTagCrossRef::class,
        DownloadSourceLedgerEntity::class,
        VideoMarkerEntity::class
    ],
    version = 5,
    exportSchema = true
)
abstract class RonnyDatabase : RoomDatabase() {
    abstract fun bookmarkDao(): BookmarkDao
    abstract fun historyDao(): HistoryDao
    abstract fun tabDao(): TabDao
    abstract fun vaultFolderDao(): VaultFolderDao
    abstract fun downloadDao(): DownloadDao
    abstract fun downloadChunkDao(): DownloadChunkDao
    abstract fun tagDao(): TagDao
    abstract fun downloadSourceLedgerDao(): DownloadSourceLedgerDao
    abstract fun videoMarkerDao(): VideoMarkerDao

    companion object {
        @Volatile
        private var INSTANCE: RonnyDatabase? = null

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `video_markers` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `videoId` TEXT NOT NULL,
                        `timestampMs` INTEGER NOT NULL,
                        `noteText` TEXT NOT NULL,
                        `createdAt` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_video_markers_videoId` ON `video_markers` (`videoId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_video_markers_timestampMs` ON `video_markers` (`timestampMs`)")
            }
        }

        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `download_chunks` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `downloadId` TEXT NOT NULL,
                        `chunkIndex` INTEGER NOT NULL,
                        `startByte` INTEGER NOT NULL,
                        `currentByte` INTEGER NOT NULL,
                        `endByte` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_download_chunks_downloadId` ON `download_chunks` (`downloadId`)")
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_download_chunks_downloadId_chunkIndex` ON `download_chunks` (`downloadId`, `chunkIndex`)")
            }
        }

        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `tags` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `name` TEXT NOT NULL COLLATE NOCASE,
                        `colorHex` TEXT,
                        `createdAt` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_tags_name` ON `tags` (`name`)")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `download_tag_cross_ref` (
                        `downloadId` TEXT NOT NULL,
                        `tagId` INTEGER NOT NULL,
                        PRIMARY KEY(`downloadId`, `tagId`),
                        FOREIGN KEY(`downloadId`) REFERENCES `downloads`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE,
                        FOREIGN KEY(`tagId`) REFERENCES `tags`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_download_tag_cross_ref_tagId` ON `download_tag_cross_ref` (`tagId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_download_tag_cross_ref_downloadId` ON `download_tag_cross_ref` (`downloadId`)")
            }
        }

        private val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `downloads` ADD COLUMN `sourcePageUrl` TEXT")
                db.execSQL("ALTER TABLE `downloads` ADD COLUMN `downloadUrl` TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE `downloads` ADD COLUMN `fileSha256` TEXT")
                db.execSQL("UPDATE `downloads` SET `sourcePageUrl` = NULLIF(`pageUrl`, ''), `downloadUrl` = `sourceUrl`")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `download_source_ledger` (
                        `fileSha256` TEXT NOT NULL,
                        `sourcePageUrl` TEXT,
                        `downloadUrl` TEXT,
                        `originalFileName` TEXT NOT NULL,
                        `savedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`fileSha256`)
                    )
                    """.trimIndent()
                )
            }
        }

        fun getInstance(context: Context): RonnyDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    RonnyDatabase::class.java,
                    "ronny_browser.db"
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5)
                    .addCallback(object : Callback() {
                        override fun onOpen(db: SupportSQLiteDatabase) {
                            super.onOpen(db)
                            db.setForeignKeyConstraintsEnabled(true)
                        }

                        override fun onCreate(db: SupportSQLiteDatabase) {
                            super.onCreate(db)
                            INSTANCE?.let { database ->
                                CoroutineScope(Dispatchers.IO).launch {
                                    seedDefaults(database)
                                }
                            }
                        }
                    })
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                INSTANCE = instance
                instance
            }
        }

        private suspend fun seedDefaults(db: RonnyDatabase) {
            if (db.bookmarkDao().count() == 0) {
                db.bookmarkDao().insertAll(
                    listOf(
                        BookmarkEntity(
                            title = "Google",
                            url = "https://www.google.com",
                            folder = "Favorites",
                            faviconColor = 0xFF38BDF8L,
                            isSpeedDial = true,
                            sortOrder = 0
                        ),
                        BookmarkEntity(
                            title = "YouTube",
                            url = "https://m.youtube.com",
                            folder = "Media",
                            faviconColor = 0xFFF87171L,
                            isSpeedDial = true,
                            sortOrder = 1
                        ),
                        BookmarkEntity(
                            title = "Wikipedia",
                            url = "https://en.m.wikipedia.org",
                            folder = "Favorites",
                            faviconColor = 0xFFA78BFAL,
                            isSpeedDial = true,
                            sortOrder = 2
                        ),
                        BookmarkEntity(
                            title = "GitHub",
                            url = "https://github.com",
                            folder = "Dev",
                            faviconColor = 0xFF818CF8L,
                            isSpeedDial = true,
                            sortOrder = 3
                        ),
                        BookmarkEntity(
                            title = "Internet Archive",
                            url = "https://archive.org",
                            folder = "Media",
                            faviconColor = 0xFF34D399L,
                            isSpeedDial = true,
                            sortOrder = 4
                        ),
                        BookmarkEntity(
                            title = "Vimeo",
                            url = "https://vimeo.com",
                            folder = "Media",
                            faviconColor = 0xFF2DD4BFL,
                            isSpeedDial = true,
                            sortOrder = 5
                        ),
                        BookmarkEntity(
                            title = "Reddit",
                            url = "https://www.reddit.com",
                            folder = "Favorites",
                            faviconColor = 0xFFFB923CL,
                            isSpeedDial = true,
                            sortOrder = 6
                        ),
                        BookmarkEntity(
                            title = "MDN Docs",
                            url = "https://developer.mozilla.org",
                            folder = "Dev",
                            faviconColor = 0xFF60A5FAL,
                            isSpeedDial = true,
                            sortOrder = 7
                        )
                    )
                )
            }
            if (db.vaultFolderDao().count() == 0) {
                db.vaultFolderDao().insert(VaultFolderEntity(name = "Saved Videos", sortOrder = 0))
                db.vaultFolderDao().insert(VaultFolderEntity(name = "Music & Audio", sortOrder = 1))
                db.vaultFolderDao().insert(VaultFolderEntity(name = "Watch Later", sortOrder = 2))
            }
        }
    }
}
