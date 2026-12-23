package com.quare.bibleplanner.notification

import android.app.NotificationChannel
import android.app.NotificationManager
import androidx.core.app.NotificationManagerCompat

/*
 * Why: asked before each notification, since creating a channel again only updates its name, which follows the
 * language of the app. Sent to the system only when that name changed, not at every progress update of a download.
 */
internal class DownloadNotificationChannel(
    private val notificationManager: NotificationManagerCompat,
    private val channelId: String,
) {
    @Volatile
    private var createdName: String? = null

    fun create(channelName: String) {
        if (channelName == createdName) return
        val channel = NotificationChannel(
            channelId,
            channelName,
            NotificationManager.IMPORTANCE_LOW,
        ).apply { setShowBadge(false) }
        notificationManager.createNotificationChannel(channel)
        createdName = channelName
    }
}
