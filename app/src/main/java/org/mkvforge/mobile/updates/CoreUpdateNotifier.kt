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

/** Posts the developer mode notification for a newer MKVToolNix core library release. */
object CoreUpdateNotifier {

    const val CHANNEL_ID = "mkv_core_updates"
    const val NOTIFICATION_ID = 4202

    private fun ensureChannel(context: Context) {
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        if (manager.getNotificationChannel(CHANNEL_ID) != null) return
        val channel = NotificationChannel(
            CHANNEL_ID,
            "Core library updates",
            NotificationManager.IMPORTANCE_DEFAULT,
        ).apply {
            description = "Alerts when a newer MKVToolNix core library release is available (developer mode)"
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
        ensureChannel(context)
        val openIntent = PendingIntent.getActivity(
            context,
            10,
            Intent(Intent.ACTION_VIEW, Uri.parse(releaseUrl)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val title: String
        val text: String
        val bigText: String
        if (test) {
            title = "MKV Forge update alerts are on"
            text = "This is a test notification for developer mode."
            bigText = "Developer mode posts a notification here when a newer MKVToolNix core library release is available."
        } else {
            title = "MKV Forge: new MKVToolNix core"
            text = "New core libraries: v$version (bundled: v$bundledVersion). Tap to open the release page."
            bigText = "MKVToolNix core libraries v$version are available. This app bundles v$bundledVersion. Tap to open the release page."
        }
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
            NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, notification)
            true
        }.getOrDefault(false)
    }
}
