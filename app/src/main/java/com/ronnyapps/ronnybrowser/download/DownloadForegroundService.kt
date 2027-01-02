package com.ronnyapps.ronnybrowser.download

import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.net.wifi.WifiManager
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import androidx.core.app.NotificationCompat
import com.ronnyapps.ronnybrowser.MainActivity
import com.ronnyapps.ronnybrowser.R
import com.ronnyapps.ronnybrowser.RonnyBrowserApp
import com.ronnyapps.ronnybrowser.core.FormatUtils
import com.ronnyapps.ronnybrowser.data.local.DownloadStatus
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

/**
 * Bulletproof Foreground Service (START_STICKY, dataSync) keeping direct HTTP range & HLS
 * downloads running uninterrupted when leaving a tab, closing WebView, switching apps, or locking the screen.
 */
class DownloadForegroundService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var observerJob: Job? = null
    private lateinit var notificationManager: NotificationManager
    private var wakeLock: PowerManager.WakeLock? = null
    private var wifiLock: WifiManager.WifiLock? = null

    companion object {
        const val CHANNEL_ID = "ronny_downloads"
        const val NOTIFICATION_ID = 4101
        const val ACTION_START_QUEUE = "com.ronnyapps.ronnybrowser.action.START_QUEUE"
        const val ACTION_PAUSE_ALL = "com.ronnyapps.ronnybrowser.action.PAUSE_ALL"
    }

    override fun onCreate() {
        super.onCreate()
        notificationManager = getSystemService(NotificationManager::class.java)
        createChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val app = application as RonnyBrowserApp
        if (intent?.action == ACTION_PAUSE_ALL) {
            app.downloadEngine.pauseAll()
            stopSelfCleanly()
            return START_NOT_STICKY
        }

        val initialNotification = buildNotification(
            title = "Ronny Browser",
            text = "Preparing background download...",
            progress = 0,
            indeterminate = true,
            discreet = false
        )

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                startForeground(
                    NOTIFICATION_ID,
                    initialNotification,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
                )
            } else {
                startForeground(NOTIFICATION_ID, initialNotification)
            }
        } catch (e: Exception) {
            android.util.Log.e("RonnyDownload", "startForeground failed", e)
            releaseLocks()
            stopSelf()
            return START_NOT_STICKY
        }

        acquireLocks()

        // Immediately schedule any queued or unassigned active downloads persisted in Room DB
        serviceScope.launch {
            app.downloadEngine.scheduleNext()
        }

        if (observerJob == null) {
            observerJob = serviceScope.launch {
                combine(
                    app.downloadEngine.allDownloads,
                    app.downloadEngine.activeThreadsById,
                    app.settingsRepository.settingsFlow
                ) { downloads, threadsById, settings ->
                    Triple(downloads, threadsById, settings.discreetNotifications)
                }.collect { (downloads, threadsById, discreet) ->
                    val active = downloads.filter {
                        it.downloadStatus == DownloadStatus.DOWNLOADING ||
                            it.downloadStatus == DownloadStatus.MERGING ||
                            it.downloadStatus == DownloadStatus.QUEUED
                    }
                    if (active.isEmpty() && !app.downloadEngine.hasActiveJobs() && !app.downloadEngine.hasPendingEnqueues()) {
                        stopSelfCleanly()
                        return@collect
                    }
                    if (active.isEmpty()) {
                        return@collect
                    }

                    val primary = active.firstOrNull()
                    val avgProgress = (active.map { it.progress }.average() * 100.0).toInt().coerceIn(0, 100)
                    val totalSpeed = active.sumOf { it.speedBytesPerSec }
                    val totalThreads = active.sumOf { threadsById[it.id] ?: 0 }

                    val title = if (discreet) {
                        "Background sync"
                    } else {
                        if (active.size == 1) primary?.title ?: "Downloading media"
                        else "Downloading ${active.size} items"
                    }

                    val text = if (discreet) {
                        "$avgProgress% complete"
                    } else {
                        val speedLabel = if (totalSpeed > 0) " • ${FormatUtils.formatSpeed(totalSpeed)}" else ""
                        val threadLabel = if (totalThreads > 1) " • $totalThreads threads" else ""
                        val phase = if (primary?.downloadStatus == DownloadStatus.MERGING) {
                            "Assembling into Vault"
                        } else {
                            "$avgProgress%"
                        }
                        "$phase$speedLabel$threadLabel"
                    }

                    runCatching {
                        notificationManager.notify(
                            NOTIFICATION_ID,
                            buildNotification(
                                title = title,
                                text = text,
                                progress = avgProgress,
                                indeterminate = primary?.downloadStatus == DownloadStatus.MERGING ||
                                    (avgProgress == 0 && totalSpeed == 0L),
                                discreet = discreet
                            )
                        )
                    }.onFailure { err ->
                        android.util.Log.w("RonnyDownload", "Notification update failed: ${err.message}")
                    }
                }
            }
        }
        return START_STICKY
    }

    @SuppressLint("WakelockTimeout")
    private fun acquireLocks() {
        runCatching {
            if (wakeLock == null) {
                val pm = getSystemService(Context.POWER_SERVICE) as PowerManager
                wakeLock = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "RonnyBrowser:DownloadWakeLock").apply {
                    setReferenceCounted(false)
                }
            }
            if (wakeLock?.isHeld == false) {
                // Bounded safety timeout: 30 minutes per active session
                wakeLock?.acquire(30L * 60L * 1000L)
            }
        }
        runCatching {
            if (wifiLock == null) {
                val wm = applicationContext.getSystemService(Context.WIFI_SERVICE) as WifiManager
                val mode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    WifiManager.WIFI_MODE_FULL_LOW_LATENCY
                } else {
                    @Suppress("DEPRECATION")
                    WifiManager.WIFI_MODE_FULL_HIGH_PERF
                }
                wifiLock = wm.createWifiLock(mode, "RonnyBrowser:DownloadWifiLock").apply {
                    setReferenceCounted(false)
                }
            }
            if (wifiLock?.isHeld == false) {
                wifiLock?.acquire()
            }
        }
    }

    private fun releaseLocks() {
        runCatching { if (wakeLock?.isHeld == true) wakeLock?.release() }
        runCatching { if (wifiLock?.isHeld == true) wifiLock?.release() }
    }

    override fun onTimeout(startId: Int, fgsType: Int) {
        val app = application as? RonnyBrowserApp
        app?.downloadEngine?.pauseAll()
        stopSelfCleanly()
    }

    private fun stopSelfCleanly() {
        observerJob?.cancel()
        observerJob = null
        releaseLocks()
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onDestroy() {
        releaseLocks()
        serviceScope.cancel()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun createChannel() {
        val channel = NotificationChannel(
            CHANNEL_ID,
            getString(R.string.notification_channel_downloads),
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = getString(R.string.notification_channel_downloads_desc)
            setShowBadge(false)
        }
        notificationManager.createNotificationChannel(channel)
    }

    private fun buildNotification(
        title: String,
        text: String,
        progress: Int,
        indeterminate: Boolean,
        discreet: Boolean
    ): Notification {
        val openIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP
                putExtra("open_vault", true)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val pauseIntent = PendingIntent.getService(
            this,
            1,
            Intent(this, DownloadForegroundService::class.java).apply { action = ACTION_PAUSE_ALL },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_download)
            .setContentTitle(title)
            .setContentText(text)
            .setContentIntent(openIntent)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setVisibility(
                if (discreet) NotificationCompat.VISIBILITY_SECRET else NotificationCompat.VISIBILITY_PRIVATE
            )
            .setProgress(100, progress, indeterminate)
            .addAction(0, if (discreet) "Pause" else "Pause All", pauseIntent)
            .build()
    }
}
