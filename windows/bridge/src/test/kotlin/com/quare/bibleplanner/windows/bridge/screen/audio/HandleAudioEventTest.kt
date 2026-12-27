package com.quare.bibleplanner.windows.bridge.screen.audio

import com.quare.bibleplanner.core.chapterlistening.domain.model.ChapterAudioPlayerEvent
import com.quare.bibleplanner.core.chapterlistening.domain.model.ListeningAudioSource
import com.quare.bibleplanner.core.chapterlistening.domain.model.ListeningRemoteCommand
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.TestTimeSource

internal class HandleAudioEventTest {
    private val queue = AudioCommandQueue()
    private val player = WindowsAudioPlayer(
        queue = queue,
        timeSource = TestTimeSource(),
    )
    private val mediaSession = WindowsMediaSession(queue)
    private val handleEvent = HandleAudioEvent(
        player = player,
        mediaSession = mediaSession,
    )

    @Test
    fun `GIVEN a reported position WHEN handling it THEN the player is there`() = runTest {
        // Given
        player.play(
            source = ListeningAudioSource.File("C:\\audio\\gen-1.mp3"),
            position = Duration.ZERO,
            speed = 1f,
            playbackId = 3,
        )
        val play = queue.commands.first() as AudioCommand.Play
        val event = AudioEvent.Position(
            take = play.take,
            position = 1750,
            isAdvancing = true,
        )

        // When
        handleEvent(event)

        // Then
        assertEquals(1750.milliseconds, player.position)
    }

    @Test
    fun `GIVEN an ended playback WHEN handling it THEN the player says it ended`() = runTest {
        // Given
        val event = AudioEvent.Ended(playbackId = 3)

        // When
        handleEvent(event)

        // Then
        assertEquals(ChapterAudioPlayerEvent.Ended(playbackId = 3), player.events.first())
    }

    @Test
    fun `GIVEN a failed playback WHEN handling it THEN the player says it failed`() = runTest {
        // Given
        val event = AudioEvent.Failed(
            playbackId = 3,
            isFileUnreadable = true,
        )

        // When
        handleEvent(event)

        // Then
        assertEquals(
            ChapterAudioPlayerEvent.Failed(
                playbackId = 3,
                isFileUnreadable = true,
            ),
            player.events.first(),
        )
    }

    @Test
    fun `GIVEN a pressed button WHEN handling it THEN the media session sends its command`() = runTest {
        // Given
        val event = AudioEvent.Press(button = MediaButton.Pause)

        // When
        handleEvent(event)

        // Then
        assertEquals(ListeningRemoteCommand.Pause, mediaSession.commands.first())
    }
}
