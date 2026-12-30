package com.quare.bibleplanner.core.chapterlistening.data.service

import android.app.PendingIntent
import android.content.Intent
import android.os.Bundle
import androidx.annotation.OptIn
import androidx.core.app.NotificationChannelCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.ServiceCompat
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.session.CommandButton
import androidx.media3.session.DefaultMediaNotificationProvider
import androidx.media3.session.MediaNotification
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import androidx.media3.session.SessionCommand
import androidx.media3.session.SessionResult
import co.touchlab.kermit.Logger
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture
import com.quare.bibleplanner.core.chapterlistening.R
import com.quare.bibleplanner.core.chapterlistening.domain.model.ListeningRemoteCommand
import org.koin.android.ext.android.getKoin
import org.koin.android.ext.android.inject
import kotlin.time.Duration.Companion.milliseconds

@OptIn(UnstableApi::class)
internal class ChapterListeningService :
    MediaSessionService(),
    MediaSession.Callback {
    private val player: ListeningPlayer by inject()
    private val extension: ListeningServiceExtension? by lazy { getKoin().getOrNull() }
    private val previousChapterCommand = SessionCommand(PREVIOUS_CHAPTER_ACTION, Bundle.EMPTY)
    private val nextChapterCommand = SessionCommand(NEXT_CHAPTER_ACTION, Bundle.EMPTY)
    private var mediaSession: MediaSession? = null

    // Why: Media3 draws the interval in the icon only for these lengths; any other gets the plain skip icon.
    private val skipBackIcons: Map<Long, Int> = mapOf(
        5L to CommandButton.ICON_SKIP_BACK_5,
        10L to CommandButton.ICON_SKIP_BACK_10,
        15L to CommandButton.ICON_SKIP_BACK_15,
        30L to CommandButton.ICON_SKIP_BACK_30,
    )
    private val skipForwardIcons: Map<Long, Int> = mapOf(
        5L to CommandButton.ICON_SKIP_FORWARD_5,
        10L to CommandButton.ICON_SKIP_FORWARD_10,
        15L to CommandButton.ICON_SKIP_FORWARD_15,
        30L to CommandButton.ICON_SKIP_FORWARD_30,
    )

    /*
     * Why: an episode shows seek back and forward where a chapter shows its chapter buttons, so they follow the item;
     * buttons in the back and forward slots take the place of next and previous, which stay for the hardware keys.
     */
    private val buttonsListener = object : Player.Listener {
        override fun onAvailableCommandsChanged(availableCommands: Player.Commands) {
            mediaSession?.setMediaButtonPreferences(createButtons())
        }

        override fun onSeekBackIncrementChanged(seekBackIncrementMs: Long) {
            mediaSession?.setMediaButtonPreferences(createButtons())
        }
    }

    override fun onCreate() {
        super.onCreate()
        setMediaNotificationProvider(
            createNotificationProvider(),
        )
        mediaSession = MediaSession
            .Builder(this, player)
            .setId(SESSION_ID)
            .setCallback(this)
            .setMediaButtonPreferences(createButtons())
            .apply { createSessionActivity()?.let(::setSessionActivity) }
            .build()
            .also(::addSession)
        player.addListener(buttonsListener)
    }

    /*
     * Why: up to Android 11 the system keeps this service as the receiver of the headset's keys even after the process
     * dies, and a key starts it with startForegroundService. Media3 only moves it to the foreground once something
     * plays, so with nothing to play Android would crash the app for the missing startForeground.
     */
    override fun onStartCommand(
        intent: Intent?,
        flags: Int,
        startId: Int,
    ): Int {
        val hasNothingToPlay = player.playbackState == Player.STATE_IDLE
        if (intent?.action != Intent.ACTION_MEDIA_BUTTON || !hasNothingToPlay) {
            return super.onStartCommand(intent, flags, startId)
        }
        passThroughForeground()
        // Why: a key sends its press and its release; stopping before the last start arrives would crash the same way.
        stopSelf(startId)
        return START_NOT_STICKY
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? = mediaSession

    override fun onConnect(
        session: MediaSession,
        controller: MediaSession.ControllerInfo,
    ): MediaSession.ConnectionResult = MediaSession.ConnectionResult
        .AcceptedResultBuilder(session, controller)
        .setAvailableSessionCommands(
            MediaSession.ConnectionResult.DEFAULT_SESSION_COMMANDS
                .buildUpon()
                .add(previousChapterCommand)
                .add(nextChapterCommand)
                .build(),
        ).build()

    override fun onCustomCommand(
        session: MediaSession,
        controller: MediaSession.ControllerInfo,
        customCommand: SessionCommand,
        args: Bundle,
    ): ListenableFuture<SessionResult> {
        val command = when (customCommand.customAction) {
            PREVIOUS_CHAPTER_ACTION -> ListeningRemoteCommand.PreviousChapter
            NEXT_CHAPTER_ACTION -> ListeningRemoteCommand.NextChapter
            else -> null
        }
        command?.let(player::send)
        val resultCode = if (command == null) SessionResult.RESULT_ERROR_NOT_SUPPORTED else SessionResult.RESULT_SUCCESS
        return Futures.immediateFuture(SessionResult(resultCode))
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        player.send(ListeningRemoteCommand.Stop)
        pauseAllPlayersAndStopSelf()
    }

    override fun onDestroy() {
        player.removeListener(buttonsListener)
        mediaSession?.release()
        mediaSession = null
        super.onDestroy()
    }

    private fun passThroughForeground() {
        val channel = NotificationChannelCompat
            .Builder(DefaultMediaNotificationProvider.DEFAULT_CHANNEL_ID, NotificationManagerCompat.IMPORTANCE_LOW)
            .setName(getString(DefaultMediaNotificationProvider.DEFAULT_CHANNEL_NAME_RESOURCE_ID))
            .build()
        NotificationManagerCompat.from(this).createNotificationChannel(channel)
        val notification = NotificationCompat
            .Builder(this, DefaultMediaNotificationProvider.DEFAULT_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_listening_notification)
            .build()
        try {
            startForeground(DefaultMediaNotificationProvider.DEFAULT_NOTIFICATION_ID, notification)
            ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        } catch (exception: IllegalStateException) {
            // Why: the service is exported, so another app may start it when Android 12+ allows no foreground.
            Logger.w(exception) { "Could not move the idle listening service to the foreground" }
        }
    }

    private fun createButtons(): List<CommandButton> {
        val isSkipping = player.isCommandAvailable(Player.COMMAND_SEEK_BACK)
        return if (isSkipping) {
            val seconds = player.seekBackIncrement.milliseconds.inWholeSeconds
            listOf(
                createButton(
                    icon = skipBackIcons[seconds] ?: CommandButton.ICON_SKIP_BACK,
                    label = getString(R.string.listening_skip_backward, seconds),
                    slot = CommandButton.SLOT_BACK,
                    setCommand = { setPlayerCommand(Player.COMMAND_SEEK_BACK) },
                ),
                createButton(
                    icon = skipForwardIcons[seconds] ?: CommandButton.ICON_SKIP_FORWARD,
                    label = getString(R.string.listening_skip_forward, seconds),
                    slot = CommandButton.SLOT_FORWARD,
                    setCommand = { setPlayerCommand(Player.COMMAND_SEEK_FORWARD) },
                ),
            )
        } else {
            listOf(
                createButton(
                    icon = CommandButton.ICON_REWIND,
                    label = getString(R.string.listening_previous_chapter),
                    slot = CommandButton.SLOT_BACK_SECONDARY,
                    setCommand = { setSessionCommand(previousChapterCommand) },
                ),
                createButton(
                    icon = CommandButton.ICON_FAST_FORWARD,
                    label = getString(R.string.listening_next_chapter),
                    slot = CommandButton.SLOT_FORWARD_SECONDARY,
                    setCommand = { setSessionCommand(nextChapterCommand) },
                ),
            )
        }
    }

    private fun createButton(
        icon: Int,
        label: String,
        slot: Int,
        setCommand: CommandButton.Builder.() -> CommandButton.Builder,
    ): CommandButton = CommandButton
        .Builder(icon)
        .setDisplayName(label)
        .setCommand()
        .setSlots(slot)
        .build()

    private fun createNotificationProvider(): MediaNotification.Provider = extension
        ?.let { serviceExtension ->
            ExtendedMediaNotificationProvider(
                context = this,
                extension = serviceExtension,
            ).apply { setSmallIcon(R.drawable.ic_listening_notification) }
        }?.let(::OngoingMediaNotificationProvider)
        ?: DefaultMediaNotificationProvider(this).apply { setSmallIcon(R.drawable.ic_listening_notification) }

    private fun createSessionActivity(): PendingIntent? = extension?.createSessionActivity() ?: createLaunchIntent()

    private fun createLaunchIntent(): PendingIntent? {
        val intent = packageManager.getLaunchIntentForPackage(packageName) ?: return null
        return PendingIntent.getActivity(
            this,
            0,
            intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
    }

    private companion object {
        const val SESSION_ID = "chapter_listening"
        const val PREVIOUS_CHAPTER_ACTION = "com.quare.bibleplanner.listening.PREVIOUS_CHAPTER"
        const val NEXT_CHAPTER_ACTION = "com.quare.bibleplanner.listening.NEXT_CHAPTER"
    }
}
