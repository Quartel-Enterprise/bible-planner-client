package com.quare.bibleplanner.core.chapterlistening.data.service

import android.app.PendingIntent
import androidx.core.app.NotificationCompat

// Why: the watch app adds its Ongoing Activity through it. The phone binds none, and keeps its notification as it is.
interface ListeningServiceExtension {
    // Why: what the system's media controls and the notification open.
    fun createSessionActivity(): PendingIntent

    fun extendPlayingNotification(
        notificationId: Int,
        title: String,
        builder: NotificationCompat.Builder,
    )
}
