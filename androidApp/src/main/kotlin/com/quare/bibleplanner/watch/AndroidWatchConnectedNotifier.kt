package com.quare.bibleplanner.watch

import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.quare.bibleplanner.MainActivity
import com.quare.bibleplanner.R
import com.quare.bibleplanner.core.watchlink.domain.WatchConnectedNotifier
import com.quare.bibleplanner.withAppLanguage

internal class AndroidWatchConnectedNotifier(
    private val context: Context,
) : WatchConnectedNotifier {
    private val notificationManager = NotificationManagerCompat.from(context)

    // Why: connecting asks for no notification permission, so without it the watch alone says it is connected.
    @SuppressLint("MissingPermission")
    override fun notify(watchName: String) {
        if (!notificationManager.areNotificationsEnabled()) return
        /*
         * Why: asked each time, since the service that answers the watch may start with the system's language. It also
         * changes the default locale, which the texts below are read by.
         */
        val localizedContext = context.withAppLanguage()
        createChannel(localizedContext)
        notificationManager.notify(
            NOTIFICATION_ID,
            NotificationCompat
                .Builder(context, CHANNEL_ID)
                .setContentTitle(WatchConnectedText.readTitle(watchName))
                .setContentText(WatchConnectedText.readMessage())
                .setSmallIcon(R.drawable.ic_launcher_monochrome)
                .setContentIntent(createOpenAppIntent())
                .setAutoCancel(true)
                .build(),
        )
    }

    private fun createChannel(localizedContext: Context) {
        notificationManager.createNotificationChannel(
            NotificationChannel(
                CHANNEL_ID,
                localizedContext.getString(R.string.notification_watch_channel),
                NotificationManager.IMPORTANCE_DEFAULT,
            ),
        )
    }

    // Why: its own request code, so it never replaces the extras of another notice's tap.
    private fun createOpenAppIntent(): PendingIntent = PendingIntent.getActivity(
        context,
        OPEN_APP_REQUEST_CODE,
        Intent(context, MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            .putExtra(WatchConnectedNotice.EXTRA_IS_WATCH_CONNECTED, true),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    private companion object {
        const val CHANNEL_ID = "watch_channel"
        const val NOTIFICATION_ID = 1004
        const val OPEN_APP_REQUEST_CODE = 1004
    }
}
