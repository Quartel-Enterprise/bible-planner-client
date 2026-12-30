package com.quare.bibleplanner.core.chapterlistening.data.service

import android.app.Notification
import android.os.Bundle
import androidx.annotation.OptIn
import androidx.media3.common.util.UnstableApi
import androidx.media3.session.CommandButton
import androidx.media3.session.MediaNotification
import androidx.media3.session.MediaSession
import com.google.common.collect.ImmutableList

/*
 * Why: Wear OS asks for an ongoing notification under an Ongoing Activity, and Media3 always makes its own not ongoing, as
 * the last step before building it.
 */
@OptIn(UnstableApi::class)
internal class OngoingMediaNotificationProvider(
    private val provider: MediaNotification.Provider,
) : MediaNotification.Provider {
    override fun createNotification(
        mediaSession: MediaSession,
        mediaButtonPreferences: ImmutableList<CommandButton>,
        actionFactory: MediaNotification.ActionFactory,
        onNotificationChangedCallback: MediaNotification.Provider.Callback,
    ): MediaNotification = provider
        .createNotification(
            mediaSession,
            mediaButtonPreferences,
            actionFactory,
        ) { notification ->
            onNotificationChangedCallback.onNotificationChanged(
                notification.toOngoing(mediaSession),
            )
        }.toOngoing(mediaSession)

    override fun handleCustomCommand(
        session: MediaSession,
        action: String,
        extras: Bundle,
    ): Boolean = provider.handleCustomCommand(
        session,
        action,
        extras,
    )

    override fun getNotificationChannelInfo(): MediaNotification.Provider.NotificationChannelInfo =
        provider.notificationChannelInfo

    private fun MediaNotification.toOngoing(mediaSession: MediaSession): MediaNotification = apply {
        if (mediaSession.player.playWhenReady) {
            notification.flags = notification.flags or Notification.FLAG_ONGOING_EVENT
        }
    }
}
