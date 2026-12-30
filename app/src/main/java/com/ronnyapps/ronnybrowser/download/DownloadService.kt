package com.ronnyapps.ronnybrowser.download

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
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

class DownloadService : Service() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var observerJob: Job? = null
    private lateinit var notificationManager: NotificationManager

    companion object {
        const val CHANNEL_ID = "ronny_downloads"
        const val NOTIFICATION_ID = 4101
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
            text = "Preparing download...",
            progress = 0,
            indeterminate = true,
            discreet = false
        )

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(
                NOTIFICATION_ID,
                initialNotification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
            )
        } else {
            startForeground(NOTIFICATION_ID, initialNotification)
        }

        if (observerJob == null) {
            observerJob = scope.launch {
                app.downloadEngine.scheduleNext()
                combine(
                    app.downloadEngine.allDownloads,
                    app.settingsRepository.settingsFlow
                ) { downloads, settings ->
                    downloads to settings.discreetNotifications
                }.collect { (downloads, discreet) ->
                    val active = downloads.filter {
                        it.downloadStatus == DownloadStatus.DOWNLOADING ||
                            it.downloadStatus == DownloadStatus.MERGING ||
                            it.downloadStatus == DownloadStatus.QUEUED
                    }
                    if (active.isEmpty() && !app.downloadEngine.hasActiveJobs()) {
                        stopSelfCleanly()
                        return@collect
                    }

                    val primary = active.firstOrNull()
                    val avgProgress = if (active.isNotEmpty()) {
                        (active.map { it.progress }.average() * 100.0).toInt().coerceIn(0, 100)
                    } else 0
                    val totalSpeed = active.sumOf { it.speedBytesPerSec }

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
                        val phase = if (primary?.downloadStatus == DownloadStatus.MERGING) "Merging into Vault" else "$avgProgress%"
                        "$phase$speedLabel"
                    }

                    notificationManager.notify(
                        NOTIFICATION_ID,
                        buildNotification(
                            title = title,
                            text = text,
                            progress = avgProgress,
                            indeterminate = primary?.downloadStatus == DownloadStatus.MERGING || (avgProgress == 0 && totalSpeed == 0L),
                            discreet = discreet
                        )
                    )
                }
            }
        }
        return START_NOT_STICKY
    }

    override fun onTimeout(startId: Int, fgsType: Int) {
        val app = application as? RonnyBrowserApp
        app?.downloadEngine?.pauseAll()
        stopSelfCleanly()
    }

    private fun stopSelfCleanly() {
        observerJob?.cancel()
        observerJob = null
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onDestroy() {
        scope.cancel()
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
            Intent(this, DownloadService::class.java).apply { action = ACTION_PAUSE_ALL },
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
