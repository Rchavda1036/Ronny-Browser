package com.ronnyapps.ronnybrowser

import android.app.Application
import com.ronnyapps.ronnybrowser.browser.AdBlockerEngine
import com.ronnyapps.ronnybrowser.data.local.RonnyDatabase
import com.ronnyapps.ronnybrowser.data.repository.BrowserRepository
import com.ronnyapps.ronnybrowser.data.repository.SettingsRepository
import com.ronnyapps.ronnybrowser.download.DownloadEngine
import com.ronnyapps.ronnybrowser.download.VaultStorage

class RonnyBrowserApp : Application() {
    lateinit var database: RonnyDatabase
        private set
    lateinit var settingsRepository: SettingsRepository
        private set
    lateinit var browserRepository: BrowserRepository
        private set
    lateinit var adBlockerEngine: AdBlockerEngine
        private set
    lateinit var vaultStorage: VaultStorage
        private set
    lateinit var downloadEngine: DownloadEngine
        private set

    override fun onCreate() {
        super.onCreate()
        database = RonnyDatabase.getInstance(this)
        settingsRepository = SettingsRepository(this)
        browserRepository = BrowserRepository(
            bookmarkDao = database.bookmarkDao(),
            historyDao = database.historyDao(),
            tabDao = database.tabDao()
        )
        adBlockerEngine = AdBlockerEngine(this)
        vaultStorage = VaultStorage(this).also { it.ensureInitialized() }
        downloadEngine = DownloadEngine(
            context = this,
            downloadDao = database.downloadDao(),
            downloadChunkDao = database.downloadChunkDao(),
            vaultStorage = vaultStorage,
            settingsRepository = settingsRepository,
            videoMarkerDao = database.videoMarkerDao(),
            tagDao = database.tagDao(),
            ledgerDao = database.downloadSourceLedgerDao()
        )
    }
}
