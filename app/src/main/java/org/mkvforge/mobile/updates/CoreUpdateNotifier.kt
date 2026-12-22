// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 AnantoArafin

package org.mkvforge.mobile.updates

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import org.mkvforge.mobile.R

/** Posts the developer mode notifications for newer core library releases. */
object CoreUpdateNotifier {

    const val CHANNEL_ID = "mkv_core_updates"
    const val NOTIFICATION_ID = 4202
    const val FFMPEG_NOTIFICATION_ID = 4203

    private fun ensureChannel(context: Context) {
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        if (manager.getNotificationChannel(CHANNEL_ID) != null) return
        val channel = NotificationChannel(
            CHANNEL_ID,
            "Core library updates",
            NotificationManager.IMPORTANCE_DEFAULT,
        ).apply {
            description = "Alerts when a newer MKVToolNix or FFmpeg core release is available (developer mode)"
        }
        manager.createNotificationChannel(channel)
    }

    /** Posts the notification. Returns false when Android blocks notifications for the app. */
    fun show(
        context: Context,
        version: String,
        releaseUrl: String,
        bundledVersion: String = CoreUpdateChecker.BUNDLED_CORE_VERSION,
        test: Boolean = false,
    ): Boolean {
        val title: String
        val text: String
        val bigText: String
        if (test) {
            title = "MKV Forge update alerts are on"
            text = "This is a test notification for developer mode."
            bigText = "Developer mode posts a notification here when a newer MKVToolNix or FFmpeg core release is available."
        } else {
            title = "MKV Forge: new MKVToolNix core"
            text = "New core libraries: v$version (bundled: v$bundledVersion). Tap to open the release page."
            bigText = "MKVToolNix core libraries v$version are available. This app bundles v$bundledVersion. Tap to open the release page."
        }
        return post(context, NOTIFICATION_ID, 10, title, text, bigText, releaseUrl)
    }

    /** Posts the notification for a newer FFmpeg release. */
    fun showFfmpeg(
        context: Context,
        version: String,
        releaseUrl: String,
        bundledVersion: String = CoreUpdateChecker.BUNDLED_FFMPEG_VERSION,
    ): Boolean {
        return post(
            context = context,
            id = FFMPEG_NOTIFICATION_ID,
            requestCode = 11,
            title = "MKV Forge: new FFmpeg",
            text = "New FFmpeg: v$version (bundled: v$bundledVersion). Tap to open the FFmpeg release page.",
            bigText = "FFmpeg v$version is available. This app bundles v$bundledVersion. Tap to open the FFmpeg release page.",
            releaseUrl = releaseUrl,
        )
    }

    private fun post(
        context: Context,
        id: Int,
        requestCode: Int,
        title: String,
        text: String,
        bigText: String,
        releaseUrl: String,
    ): Boolean {
        ensureChannel(context)
        val openIntent = PendingIntent.getActivity(
            context,
            requestCode,
            Intent(Intent.ACTION_VIEW, Uri.parse(releaseUrl)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_mkv)
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(bigText))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setContentIntent(openIntent)
            .setAutoCancel(true)
            .build()
        return runCatching {
            NotificationManagerCompat.from(context).notify(id, notification)
            true
        }.getOrDefault(false)
    }
}
