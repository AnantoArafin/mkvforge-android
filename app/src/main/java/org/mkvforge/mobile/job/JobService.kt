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

/** Keeps a running mux/extract/edit job alive and visible while the app is in the background. */
class JobService : Service() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var foregroundStarted = false

    override fun onCreate() {
        super.onCreate()
        createChannel()
        val initial = buildNotification(JobManager.status.value)
        ServiceCompat.startForeground(
            this,
            NOTIFICATION_ID,
            initial,
            ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC,
        )
        foregroundStarted = true

        scope.launch {
            JobManager.status.collectLatest { status ->
                if (status is JobStatus.Running) {
                    updateNotification(buildNotification(status))
                } else {
                    if (foregroundStarted) {
                        ServiceCompat.stopForeground(this@JobService, ServiceCompat.STOP_FOREGROUND_REMOVE)
                        foregroundStarted = false
                    }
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

    private fun createChannel() {
        val manager = getSystemService(NotificationManager::class.java)
        val channel = NotificationChannel(
            CHANNEL_ID,
            "Mux and extract jobs",
            NotificationManager.IMPORTANCE_LOW,
        ).apply {
            description = "Progress for running MKV Forge jobs"
            setShowBadge(false)
        }
        manager.createNotificationChannel(channel)
    }

    private fun buildNotification(status: JobStatus): Notification {
        val openIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val builder = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_mkv)
            .setContentIntent(openIntent)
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

    private fun updateNotification(notification: Notification) {
        runCatching { NotificationManagerCompat.from(this).notify(NOTIFICATION_ID, notification) }
    }

    companion object {
        const val CHANNEL_ID = "mkv_jobs"
        const val NOTIFICATION_ID = 4201
        const val ACTION_CANCEL = "org.mkvforge.mobile.action.CANCEL_JOB"
    }
}
