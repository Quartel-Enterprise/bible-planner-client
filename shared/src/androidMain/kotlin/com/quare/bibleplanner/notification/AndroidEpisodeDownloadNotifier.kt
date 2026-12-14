package com.quare.bibleplanner.notification

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.pm.ServiceInfo
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.work.ForegroundInfo
import kotlin.math.roundToInt

// Why: the notice Android shows while an episode downloads as a foreground service, which the worker owns.
internal class AndroidEpisodeDownloadNotifier(
    private val context: Context,
    private val stringProvider: NotificationStringProvider,
) {
    init {
        val channel = NotificationChannel(
            CHANNEL_ID,
            stringProvider.getEpisodeDownloadChannelName(),
            NotificationManager.IMPORTANCE_LOW,
        ).apply { setShowBadge(false) }
        NotificationManagerCompat.from(context).createNotificationChannel(channel)
    }

    fun buildForegroundInfo(
        workId: String,
        progress: Float,
    ): ForegroundInfo {
        val percent = (progress * PERCENT).roundToInt()
        val notification = NotificationCompat
            .Builder(context, CHANNEL_ID)
            .setContentTitle(stringProvider.getEpisodeDownloadTitle())
            .setContentText(
                if (percent >
                    0
                ) {
                    stringProvider.getPreparingProgress(percent)
                } else {
                    stringProvider.getPreparingStarting()
                },
            ).setProgress(PERCENT, percent, percent == 0)
            .setSmallIcon(android.R.drawable.stat_sys_download)
            .setContentIntent(createOpenAppIntent())
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()
        val notificationId = "$NOTIFICATION_PREFIX$workId".hashCode()
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ForegroundInfo(notificationId, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC)
        } else {
            ForegroundInfo(notificationId, notification)
        }
    }

    // Why: its own request code, so it never replaces the extras of the Bible download's tap intent.
    private fun createOpenAppIntent(): PendingIntent? =
        context.packageManager.getLaunchIntentForPackage(context.packageName)?.let { intent ->
            PendingIntent.getActivity(
                context,
                OPEN_APP_REQUEST_CODE,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
        }

    private companion object {
        const val CHANNEL_ID = "episode_download_channel"
        const val NOTIFICATION_PREFIX = "episode_download_"
        const val OPEN_APP_REQUEST_CODE = 1002
        const val PERCENT = 100
    }
}
