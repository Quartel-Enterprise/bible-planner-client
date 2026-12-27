package com.quare.bibleplanner.windows.bridge.screen.audio

import com.quare.bibleplanner.core.chapterlistening.domain.model.ListeningRemoteCommand
import com.quare.bibleplanner.core.chapterlistening.domain.model.ListeningTimeModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.NowPlayingArtworkModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.NowPlayingModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.NowPlayingNavigationModel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

internal class WindowsMediaSessionTest {
    private val queue = AudioCommandQueue()
    private val mediaSession = WindowsMediaSession(queue)

    @Test
    fun `GIVEN several requests WHEN asking for activation THEN each is granted`() {
        // Given
        val requestCount = 2

        // When
        val answers = List(requestCount) { mediaSession.requestActivation() }

        // Then
        assertTrue(answers.all { isActivated -> isActivated })
    }

    @Test
    fun `GIVEN an episode playing WHEN updating THEN shows it with its picture and buttons that skip in time`() =
        runTest {
            // Given
            val nowPlaying = NowPlayingModel(
                chapterTitle = "Episode 1",
                subtitle = "Series",
                verseNumber = null,
                artwork = NowPlayingArtworkModel(
                    url = "https://example.com/cover.webp?grant=a",
                    cacheKey = "cover",
                ),
                navigation = NowPlayingNavigationModel.Skip(interval = 15.seconds),
                time = ListeningTimeModel(
                    elapsed = 5250.milliseconds,
                    total = 10.minutes,
                ),
                isAudioLoaded = true,
                isPlaying = true,
            )

            // When
            mediaSession.update(nowPlaying)

            // Then
            assertEquals<AudioCommand>(
                AudioCommand.Show(
                    title = "Episode 1",
                    subtitle = "Series",
                    artworkUrl = "https://example.com/cover.webp?grant=a",
                    artworkKey = "cover",
                    canSkip = true,
                    elapsed = 5250,
                    total = 600_000,
                    isLoaded = true,
                    isPlaying = true,
                ),
                queue.commands.first(),
            )
        }

    @Test
    fun `GIVEN a chapter that loads WHEN updating THEN shows it with no picture and no skipping in time`() = runTest {
        // Given
        val nowPlaying = NowPlayingModel(
            chapterTitle = "Genesis 1",
            subtitle = "NVI",
            verseNumber = 2,
            artwork = null,
            navigation = NowPlayingNavigationModel.Tracks,
            time = ListeningTimeModel(
                elapsed = 0.seconds,
                total = 1.minutes,
            ),
            isAudioLoaded = false,
            isPlaying = false,
        )

        // When
        mediaSession.update(nowPlaying)

        // Then
        assertEquals<AudioCommand>(
            AudioCommand.Show(
                title = "Genesis 1",
                subtitle = "NVI",
                artworkUrl = null,
                artworkKey = null,
                canSkip = false,
                elapsed = 0,
                total = 60_000,
                isLoaded = false,
                isPlaying = false,
            ),
            queue.commands.first(),
        )
    }

    @Test
    fun `GIVEN an active session WHEN deactivating THEN hides the media controls`() = runTest {
        // Given
        mediaSession.requestActivation()

        // When
        mediaSession.deactivate()

        // Then
        assertEquals(AudioCommand.Hide, queue.commands.first())
    }

    @Test
    fun `GIVEN every button WHEN pressing each THEN each becomes its command`() = runTest {
        // Given
        val commandOfButton = mapOf(
            MediaButton.Play to ListeningRemoteCommand.Play,
            MediaButton.Pause to ListeningRemoteCommand.Pause,
            MediaButton.Stop to ListeningRemoteCommand.Stop,
            MediaButton.Next to ListeningRemoteCommand.NextVerse,
            MediaButton.Previous to ListeningRemoteCommand.PreviousVerse,
            MediaButton.FastForward to ListeningRemoteCommand.SkipForward,
            MediaButton.Rewind to ListeningRemoteCommand.SkipBackward,
        )

        // When
        MediaButton.entries.forEach(mediaSession::onPress)

        // Then
        assertEquals(
            MediaButton.entries.map(commandOfButton::get),
            mediaSession.commands.take(MediaButton.entries.size).toList(),
        )
    }
}
