package com.quare.bibleplanner.core.chapterlistening.data.service

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat

internal class RecordingServiceExtension(
    private val context: Context,
) : ListeningServiceExtension {
    val titles = mutableListOf<String>()
    val notificationIds = mutableListOf<Int>()

    override fun createSessionActivity(): PendingIntent = PendingIntent.getActivity(
        context,
        0,
        Intent(),
        PendingIntent.FLAG_IMMUTABLE,
    )

    override fun extendPlayingNotification(
        notificationId: Int,
        title: String,
        builder: NotificationCompat.Builder,
    ) {
        titles += title
        notificationIds += notificationId
        builder.setCategory(CATEGORY)
    }

    companion object {
        const val CATEGORY = NotificationCompat.CATEGORY_TRANSPORT
    }
}
