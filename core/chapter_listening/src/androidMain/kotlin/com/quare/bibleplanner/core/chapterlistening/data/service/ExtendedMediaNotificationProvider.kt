package com.quare.bibleplanner.core.chapterlistening.data.service

import android.content.Context
import androidx.annotation.OptIn
import androidx.core.app.NotificationCompat
import androidx.media3.common.util.UnstableApi
import androidx.media3.session.CommandButton
import androidx.media3.session.DefaultMediaNotificationProvider
import androidx.media3.session.MediaNotification
import androidx.media3.session.MediaSession
import com.google.common.collect.ImmutableList

/*
 * Why: adding the actions is the only step of Media3's notification that hands out its builder. Media3 draws it again on
 * every change, so one drawn while paused comes out without the extension.
 */
@OptIn(UnstableApi::class)
internal class ExtendedMediaNotificationProvider(
    private val extension: ListeningServiceExtension,
    context: Context,
) : DefaultMediaNotificationProvider(context) {
    override fun addNotificationActions(
        mediaSession: MediaSession,
        mediaButtons: ImmutableList<CommandButton>,
        builder: NotificationCompat.Builder,
        actionFactory: MediaNotification.ActionFactory,
    ): IntArray {
        val player = mediaSession.player
        if (player.playWhenReady) {
            extension.extendPlayingNotification(
                notificationId = DEFAULT_NOTIFICATION_ID,
                // Why: the title carries the verse, which would change the watch face every few seconds.
                title = player.mediaMetadata.albumTitle
                    ?.toString()
                    .orEmpty(),
                builder = builder,
            )
        }
        return super.addNotificationActions(
            mediaSession,
            mediaButtons,
            builder,
            actionFactory,
        )
    }
}
