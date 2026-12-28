// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 AnantoArafin

package org.mkvforge.mobile.job

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.IBinder
import android.os.SystemClock
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.ServiceCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import org.mkvforge.mobile.MainActivity
import org.mkvforge.mobile.R
import org.mkvforge.mobile.data.AppPreferences

/** Keeps a running job alive while the app is in the background and posts the result. */
class JobService : Service() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var foregroundStarted = false

    override fun onCreate() {
        super.onCreate()
        createChannels()
        val initial = buildNotification(JobManager.status.value)
        ServiceCompat.startForeground(
            this,
            NOTIFICATION_ID,
            initial,
            ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC,
        )
        foregroundStarted = true

        scope.launch {
            var lastNotifyAt = 0L
            JobManager.status.collectLatest { status ->
                if (status is JobStatus.Running) {
                    // A tool can report progress many times per second. Post at most every 500 ms
                    // so the notification update does not slow the UI or drain the battery.
                    val now = SystemClock.elapsedRealtime()
                    if (lastNotifyAt == 0L || now - lastNotifyAt >= 500L) {
                        lastNotifyAt = now
                        updateNotification(buildNotification(status))
                    }
                } else {
                    if (foregroundStarted) {
                        ServiceCompat.stopForeground(this@JobService, ServiceCompat.STOP_FOREGROUND_REMOVE)
                        foregroundStarted = false
                    }
                    postResult(status)
                    stopSelf()
                }
            }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_CANCEL) {
            JobManager.cancel()
        }
        if (!foregroundStarted) {
            ServiceCompat.startForeground(
                this,
                NOTIFICATION_ID,
                buildNotification(JobManager.status.value),
                ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC,
            )
            foregroundStarted = true
        }
        return START_NOT_STICKY
    }

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun createChannels() {
        val manager = getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(
            NotificationChannel(
                CHANNEL_ID,
                "Running jobs",
                NotificationManager.IMPORTANCE_LOW,
            ).apply {
                description = "Progress for running MKV Forge jobs"
                setShowBadge(false)
            },
        )
        manager.createNotificationChannel(
            NotificationChannel(
                RESULT_CHANNEL_ID,
                "Job results",
                NotificationManager.IMPORTANCE_HIGH,
            ).apply {
                description = "Shown when a job finishes, fails or is cancelled"
            },
        )
    }

    private fun openAppIntent(): PendingIntent = PendingIntent.getActivity(
        this,
        0,
        Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    private fun buildNotification(status: JobStatus): Notification {
        val builder = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_mkv)
            .setContentIntent(openAppIntent())
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setCategory(NotificationCompat.CATEGORY_PROGRESS)

        when (status) {
            is JobStatus.Running -> {
                val percent = status.progress?.let { (it * 100).toInt().coerceIn(0, 100) }
                builder.setContentTitle("${status.kind.label} · MKV Forge")
                    .setContentText(status.detail)
                    .setOngoing(true)
                    .setProgress(100, percent ?: 0, percent == null)
                    .addAction(
                        0,
                        "Cancel",
                        PendingIntent.getService(
                            this,
                            1,
                            Intent(this, JobService::class.java).setAction(ACTION_CANCEL),
                            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
                        ),
                    )
            }
            is JobStatus.Succeeded -> builder
                .setContentTitle("${status.kind.label} finished")
                .setContentText(status.message)
                .setOngoing(false)
                .setAutoCancel(true)
            is JobStatus.Failed -> builder
                .setContentTitle("${status.kind.label} failed")
                .setContentText(status.message)
                .setOngoing(false)
                .setAutoCancel(true)
            is JobStatus.Cancelled -> builder
                .setContentTitle("${status.kind.label} cancelled")
                .setOngoing(false)
                .setAutoCancel(true)
            JobStatus.Idle -> builder.setContentTitle("MKV Forge").setContentText("Ready")
        }
        return builder.build()
    }

    /** Posts the system notification with the result. The system shows it as a pop-up banner. */
    private fun postResult(status: JobStatus) {
        val prefs = AppPreferences(this)
        if (!prefs.notificationsEnabled) return
        val title = when (status) {
            is JobStatus.Succeeded -> "${status.kind.label} finished"
            is JobStatus.Failed -> "${status.kind.label} failed"
            is JobStatus.Cancelled -> "${status.kind.label} cancelled"
            else -> return
        }
        val text = when (status) {
            is JobStatus.Succeeded -> status.message
            is JobStatus.Failed -> status.message
            is JobStatus.Cancelled -> "The job stopped before it finished."
            else -> ""
        }
        val notification = NotificationCompat.Builder(this, RESULT_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_mkv)
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setContentIntent(openAppIntent())
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_STATUS)
            .build()
        runCatching { NotificationManagerCompat.from(this).notify(RESULT_NOTIFICATION_ID, notification) }
    }

    private fun updateNotification(notification: Notification) {
        runCatching { NotificationManagerCompat.from(this).notify(NOTIFICATION_ID, notification) }
    }

    companion object {
        const val CHANNEL_ID = "mkv_jobs"
        const val RESULT_CHANNEL_ID = "mkv_results"
        const val NOTIFICATION_ID = 4201
        const val RESULT_NOTIFICATION_ID = 4202
        const val ACTION_CANCEL = "org.mkvforge.mobile.action.CANCEL_JOB"
    }
}
