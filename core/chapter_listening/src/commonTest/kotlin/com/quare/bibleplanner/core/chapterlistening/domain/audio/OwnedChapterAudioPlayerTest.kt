package com.quare.bibleplanner.core.chapterlistening.domain.audio

import com.quare.bibleplanner.core.chapterlistening.domain.controller.FakeChapterAudioPlayer
import com.quare.bibleplanner.core.chapterlistening.domain.controller.FakeListeningMediaSession
import com.quare.bibleplanner.core.chapterlistening.domain.model.ChapterAudioPlayerEvent
import com.quare.bibleplanner.core.chapterlistening.domain.model.ListeningAudioSource
import com.quare.bibleplanner.core.chapterlistening.domain.service.ChapterAudioPlayer
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

@OptIn(ExperimentalCoroutinesApi::class)
internal class OwnedChapterAudioPlayerTest {
    private val testDispatcher = UnconfinedTestDispatcher()
    private val chapterSource = ListeningAudioSource.File(path = "/cache/GEN_1.mp3")
    private val episodeSource = ListeningAudioSource.Stream(url = "https://cdn.example/episode-1.mp3")
    private val startPosition = 3.seconds

    private lateinit var focus: ListeningAudioFocus
    private lateinit var audioPlayer: FakeChapterAudioPlayer
    private lateinit var chapterPlayer: ChapterAudioPlayer
    private lateinit var episodePlayer: ChapterAudioPlayer
    private lateinit var eventsByOwner: Map<ListeningAudioOwner, MutableList<ChapterAudioPlayerEvent>>

    @Test
    fun `GIVEN the chapter owns the focus WHEN it plays THEN the player plays its source with a global id`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(owner = ListeningAudioOwner.CHAPTER)

            // When
            chapterPlayer.play(
                source = chapterSource,
                position = startPosition,
                speed = 1.5f,
                playbackId = 7,
            )

            // Then
            val play = audioPlayer.plays.single()
            assertEquals(chapterSource.path, play.audioPath)
            assertEquals(startPosition, play.position)
            assertEquals(1, play.playbackId)
            assertEquals(1.5f, audioPlayer.speed)
        }

    @Test
    fun `GIVEN the owner plays twice with the same id WHEN the second play starts THEN each gets a new global id`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(owner = ListeningAudioOwner.CHAPTER)
            playChapter(playbackId = 1)

            // When
            playChapter(playbackId = 1)

            // Then
            val ids = audioPlayer.plays.map { it.playbackId }
            assertEquals(2, ids.size)
            assertNotEquals(ids[0], ids[1])
        }

    @Test
    fun `GIVEN the episode owns the focus WHEN the chapter plays THEN the player plays nothing`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(owner = ListeningAudioOwner.EPISODE)

            // When
            playChapter(playbackId = 1)

            // Then
            assertTrue(audioPlayer.plays.isEmpty())
        }

    @Test
    fun `GIVEN no owner WHEN the chapter plays THEN the player plays nothing`() = runTest(testDispatcher) {
        // Given
        prepareScenario(owner = null)

        // When
        playChapter(playbackId = 1)

        // Then
        assertTrue(audioPlayer.plays.isEmpty())
    }

    @Test
    fun `GIVEN a chapter play WHEN the player reports its end THEN the chapter receives it with its own id`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(owner = ListeningAudioOwner.CHAPTER)
            playChapter(playbackId = 5)

            // When
            audioPlayer.emit(ChapterAudioPlayerEvent.Ended(audioPlayer.plays.last().playbackId))

            // Then
            assertEquals(listOf<ChapterAudioPlayerEvent>(ChapterAudioPlayerEvent.Ended(5)), chapterEvents())
            assertTrue(episodeEvents().isEmpty())
        }

    @Test
    fun `GIVEN an episode play WHEN the player fails THEN the episode gets the failure with its own id`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(owner = ListeningAudioOwner.EPISODE)
            playEpisode(playbackId = 9)

            // When
            audioPlayer.emit(
                ChapterAudioPlayerEvent.Failed(
                    playbackId = audioPlayer.plays.last().playbackId,
                    isFileUnreadable = true,
                ),
            )

            // Then
            assertEquals(
                listOf<ChapterAudioPlayerEvent>(
                    ChapterAudioPlayerEvent.Failed(
                        playbackId = 9,
                        isFileUnreadable = true,
                    ),
                ),
                episodeEvents(),
            )
            assertTrue(chapterEvents().isEmpty())
        }

    @Test
    fun `GIVEN no play with that id WHEN the player reports an event for it THEN nobody receives it`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(owner = ListeningAudioOwner.CHAPTER)
            playChapter(playbackId = 1)

            // When
            audioPlayer.emit(ChapterAudioPlayerEvent.Ended(playbackId = 42))

            // Then
            assertTrue(chapterEvents().isEmpty())
            assertTrue(episodeEvents().isEmpty())
        }

    @Test
    fun `GIVEN the episode took over with the same id WHEN the chapter play ends late THEN only the chapter gets it`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(owner = ListeningAudioOwner.CHAPTER)
            playChapter(playbackId = 1)
            val chapterGlobalId = audioPlayer.plays.last().playbackId
            focus.claim(ListeningAudioOwner.EPISODE)
            playEpisode(playbackId = 1)

            // When
            audioPlayer.emit(ChapterAudioPlayerEvent.Ended(chapterGlobalId))

            // Then
            assertEquals(listOf<ChapterAudioPlayerEvent>(ChapterAudioPlayerEvent.Ended(1)), chapterEvents())
            assertTrue(episodeEvents().isEmpty())
        }

    @Test
    fun `GIVEN the chapter played again WHEN its previous play ends late THEN nobody receives it`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(owner = ListeningAudioOwner.CHAPTER)
            playChapter(playbackId = 1)
            val previousGlobalId = audioPlayer.plays.last().playbackId
            playChapter(playbackId = 2)

            // When
            audioPlayer.emit(ChapterAudioPlayerEvent.Ended(previousGlobalId))

            // Then
            assertTrue(chapterEvents().isEmpty())
        }

    @Test
    fun `GIVEN the episode owns the focus WHEN the chapter controls the player THEN nothing reaches it`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(owner = ListeningAudioOwner.EPISODE)

            // When
            chapterPlayer.pause()
            chapterPlayer.seekTo(startPosition)
            chapterPlayer.setSpeed(2f)
            chapterPlayer.release()

            // Then
            assertEquals(0, audioPlayer.pauseCount)
            assertTrue(audioPlayer.seeks.isEmpty())
            assertNull(audioPlayer.speed)
            assertEquals(0, audioPlayer.releaseCount)
        }

    @Test
    fun `GIVEN the chapter owns the focus WHEN it pauses seeks changes speed and releases THEN all reach the player`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(owner = ListeningAudioOwner.CHAPTER)

            // When
            chapterPlayer.pause()
            chapterPlayer.seekTo(startPosition)
            chapterPlayer.setSpeed(2f)
            chapterPlayer.release()

            // Then
            assertEquals(1, audioPlayer.pauseCount)
            assertEquals(listOf(startPosition), audioPlayer.seeks)
            assertEquals(2f, audioPlayer.speed)
            assertEquals(1, audioPlayer.releaseCount)
        }

    @Test
    fun `GIVEN the player at a position WHEN the owner reads it THEN gets the player position`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(owner = ListeningAudioOwner.CHAPTER)
            audioPlayer.position = startPosition

            // When
            val position = chapterPlayer.position

            // Then
            assertEquals(startPosition, position)
        }

    @Test
    fun `GIVEN the player at a position WHEN a non owner reads it THEN gets zero`() = runTest(testDispatcher) {
        // Given
        prepareScenario(owner = ListeningAudioOwner.EPISODE)
        audioPlayer.position = startPosition

        // When
        val position = chapterPlayer.position

        // Then
        assertEquals(Duration.ZERO, position)
    }

    @Test
    fun `GIVEN a player without support nor streaming WHEN reading them from a view THEN mirrors the player`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(owner = ListeningAudioOwner.EPISODE)
            audioPlayer.isSupported = false
            audioPlayer.supportsStreaming = false

            // When
            val flags = listOf(chapterPlayer.isSupported, chapterPlayer.supportsStreaming)

            // Then
            assertEquals(listOf(false, false), flags)
        }

    @Test
    fun `GIVEN a player with support and streaming WHEN reading them from a view THEN mirrors the player`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(owner = null)

            // When
            val flags = listOf(episodePlayer.isSupported, episodePlayer.supportsStreaming)

            // Then
            assertEquals(listOf(true, true), flags)
        }

    private fun playChapter(playbackId: Int) {
        chapterPlayer.play(
            source = chapterSource,
            position = Duration.ZERO,
            speed = 1f,
            playbackId = playbackId,
        )
    }

    private fun playEpisode(playbackId: Int) {
        episodePlayer.play(
            source = episodeSource,
            position = Duration.ZERO,
            speed = 1f,
            playbackId = playbackId,
        )
    }

    private fun chapterEvents(): List<ChapterAudioPlayerEvent> = eventsByOwner.getValue(ListeningAudioOwner.CHAPTER)

    private fun episodeEvents(): List<ChapterAudioPlayerEvent> = eventsByOwner.getValue(ListeningAudioOwner.EPISODE)

    private fun TestScope.prepareScenario(owner: ListeningAudioOwner?) {
        audioPlayer = FakeChapterAudioPlayer()
        focus = ListeningAudioFocus(
            audioPlayer = audioPlayer,
            mediaSession = FakeListeningMediaSession(canActivate = true),
            scope = backgroundScope,
        )
        chapterPlayer = focus.playerFor(ListeningAudioOwner.CHAPTER)
        episodePlayer = focus.playerFor(ListeningAudioOwner.EPISODE)
        eventsByOwner = ListeningAudioOwner.entries.associateWith { mutableListOf() }
        backgroundScope.launch {
            chapterPlayer.events.collect {
                eventsByOwner.getValue(ListeningAudioOwner.CHAPTER) +=
                    it
            }
        }
        backgroundScope.launch {
            episodePlayer.events.collect {
                eventsByOwner.getValue(ListeningAudioOwner.EPISODE) +=
                    it
            }
        }
        owner?.let(focus::claim)
    }
}
