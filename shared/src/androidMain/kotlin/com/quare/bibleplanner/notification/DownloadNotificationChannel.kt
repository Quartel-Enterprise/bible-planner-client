package com.quare.bibleplanner.notification

import android.app.NotificationChannel
import android.app.NotificationManager
import androidx.core.app.NotificationManagerCompat

/*
 * Why: called before each notification, since creating a channel again only updates its name, which follows the
 * language of the app.
 */
internal fun NotificationManagerCompat.createDownloadChannel(
    channelId: String,
    channelName: String,
) {
    val channel = NotificationChannel(
        channelId,
        channelName,
        NotificationManager.IMPORTANCE_LOW,
    ).apply { setShowBadge(false) }
    createNotificationChannel(channel)
}
