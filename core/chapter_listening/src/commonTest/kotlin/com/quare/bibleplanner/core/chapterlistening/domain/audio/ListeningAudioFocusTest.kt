package com.quare.bibleplanner.core.chapterlistening.domain.audio

import com.quare.bibleplanner.core.chapterlistening.domain.controller.FakeChapterAudioPlayer
import com.quare.bibleplanner.core.chapterlistening.domain.controller.FakeListeningMediaSession
import com.quare.bibleplanner.core.chapterlistening.domain.model.AudioInterruptionModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.ListeningRemoteCommand
import com.quare.bibleplanner.core.chapterlistening.domain.model.ListeningTimeModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.NowPlayingModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.NowPlayingNavigationModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.seconds

@OptIn(ExperimentalCoroutinesApi::class)
internal class ListeningAudioFocusTest {
    private val testDispatcher = UnconfinedTestDispatcher()
    private val episodeNowPlaying = NowPlayingModel(
        chapterTitle = "Genesis podcast",
        subtitle = "Episode 1",
        verseNumber = null,
        artwork = null,
        navigation = NowPlayingNavigationModel.Skip(10.seconds),
        time = ListeningTimeModel(
            elapsed = 10.seconds,
            total = 60.seconds,
        ),
        isAudioLoaded = true,
        isPlaying = true,
    )

    private lateinit var focus: ListeningAudioFocus
    private lateinit var audioPlayer: FakeChapterAudioPlayer
    private lateinit var mediaSession: FakeListeningMediaSession
    private lateinit var ownersSeenOnChapterReplaced: MutableList<ListeningAudioOwner?>
    private lateinit var commandsByOwner: Map<ListeningAudioOwner, MutableList<ListeningRemoteCommand>>
    private lateinit var interruptionsByOwner: Map<ListeningAudioOwner, MutableList<AudioInterruptionModel>>

    @Test
    fun `GIVEN no owner WHEN claiming for the chapter THEN the chapter owns the focus`() = runTest(testDispatcher) {
        // Given
        prepareScenario()

        // When
        focus.claim(ListeningAudioOwner.CHAPTER)

        // Then
        assertEquals(ListeningAudioOwner.CHAPTER, focus.owner.value)
        assertTrue(ownersSeenOnChapterReplaced.isEmpty())
    }

    @Test
    fun `GIVEN the chapter owns the focus WHEN the chapter claims it again THEN the chapter is not replaced`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            focus.claim(ListeningAudioOwner.CHAPTER)

            // When
            focus.claim(ListeningAudioOwner.CHAPTER)

            // Then
            assertTrue(ownersSeenOnChapterReplaced.isEmpty())
            assertEquals(ListeningAudioOwner.CHAPTER, focus.owner.value)
        }

    @Test
    fun `GIVEN the chapter owns the focus WHEN an episode claims it THEN replaces the chapter while it still owns`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            focus.claim(ListeningAudioOwner.CHAPTER)

            // When
            focus.claim(ListeningAudioOwner.EPISODE)

            // Then
            assertEquals(listOf<ListeningAudioOwner?>(ListeningAudioOwner.CHAPTER), ownersSeenOnChapterReplaced)
            assertEquals(ListeningAudioOwner.EPISODE, focus.owner.value)
        }

    @Test
    fun `GIVEN a chapter that pauses when replaced WHEN an episode claims THEN the pause reaches the player`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(isChapterPausingOnReplace = true)
            focus.claim(ListeningAudioOwner.CHAPTER)

            // When
            focus.claim(ListeningAudioOwner.EPISODE)

            // Then
            assertEquals(1, audioPlayer.pauseCount)
        }

    @Test
    fun `GIVEN an episode updated its now playing while the chapter owned WHEN the episode claims THEN publishes it`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            focus.claim(ListeningAudioOwner.CHAPTER)
            focus.sessionFor(ListeningAudioOwner.EPISODE).update(episodeNowPlaying)

            // When
            focus.claim(ListeningAudioOwner.EPISODE)

            // Then
            assertEquals(listOf(episodeNowPlaying), mediaSession.updates)
        }

    @Test
    fun `GIVEN an owner without a now playing WHEN it claims the focus THEN publishes nothing`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            focus.claim(ListeningAudioOwner.CHAPTER)

            // When
            focus.claim(ListeningAudioOwner.EPISODE)

            // Then
            assertTrue(mediaSession.updates.isEmpty())
        }

    @Test
    fun `GIVEN the chapter owns the focus WHEN a remote command arrives THEN only the chapter receives it`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            focus.claim(ListeningAudioOwner.CHAPTER)

            // When
            mediaSession.commands.emit(ListeningRemoteCommand.Pause)

            // Then
            assertEquals(listOf<ListeningRemoteCommand>(ListeningRemoteCommand.Pause), chapterCommands())
            assertTrue(episodeCommands().isEmpty())
        }

    @Test
    fun `GIVEN no owner yet WHEN a remote command arrives THEN every owner receives it`() = runTest(testDispatcher) {
        // Given
        prepareScenario()

        // When
        mediaSession.commands.emit(ListeningRemoteCommand.Play)

        // Then
        assertEquals(listOf<ListeningRemoteCommand>(ListeningRemoteCommand.Play), chapterCommands())
        assertEquals(listOf<ListeningRemoteCommand>(ListeningRemoteCommand.Play), episodeCommands())
    }

    @Test
    fun `GIVEN a command while nobody listened WHEN the episode starts listening THEN it is not replayed`() =
        runTest(testDispatcher) {
            // Given
            val session = FakeListeningMediaSession(canActivate = true)
            val lateFocus = ListeningAudioFocus(
                audioPlayer = FakeChapterAudioPlayer(),
                mediaSession = session,
                scope = backgroundScope,
            )
            session.commands.emit(ListeningRemoteCommand.Stop)
            val received = mutableListOf<ListeningRemoteCommand>()

            // When
            backgroundScope.launch {
                lateFocus.sessionFor(ListeningAudioOwner.EPISODE).commands.collect { received += it }
            }

            // Then
            assertTrue(received.isEmpty())
        }

    @Test
    fun `GIVEN an episode owns the focus WHEN a call interrupts THEN only the episode receives it`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            focus.claim(ListeningAudioOwner.EPISODE)

            // When
            mediaSession.interruptions.emit(AudioInterruptionModel.BEGAN)

            // Then
            assertTrue(interruptionsByOwner.getValue(ListeningAudioOwner.CHAPTER).isEmpty())
            assertEquals(
                listOf(AudioInterruptionModel.BEGAN),
                interruptionsByOwner.getValue(ListeningAudioOwner.EPISODE),
            )
        }

    @Test
    fun `GIVEN no owner yet WHEN a call interrupts THEN every owner receives it`() = runTest(testDispatcher) {
        // Given
        prepareScenario()

        // When
        mediaSession.interruptions.emit(AudioInterruptionModel.BEGAN)

        // Then
        assertEquals(listOf(AudioInterruptionModel.BEGAN), interruptionsByOwner.getValue(ListeningAudioOwner.CHAPTER))
        assertEquals(listOf(AudioInterruptionModel.BEGAN), interruptionsByOwner.getValue(ListeningAudioOwner.EPISODE))
    }

    @Test
    fun `GIVEN a new focus WHEN reading its owner THEN nobody owns it`() = runTest(testDispatcher) {
        // Given
        prepareScenario()

        // When
        val owner = focus.owner.value

        // Then
        assertNull(owner)
    }

    private fun chapterCommands(): List<ListeningRemoteCommand> = commandsByOwner.getValue(ListeningAudioOwner.CHAPTER)

    private fun episodeCommands(): List<ListeningRemoteCommand> = commandsByOwner.getValue(ListeningAudioOwner.EPISODE)

    private fun TestScope.prepareScenario(isChapterPausingOnReplace: Boolean = false) {
        audioPlayer = FakeChapterAudioPlayer()
        mediaSession = FakeListeningMediaSession(canActivate = true)
        focus = ListeningAudioFocus(
            audioPlayer = audioPlayer,
            mediaSession = mediaSession,
            scope = backgroundScope,
        )
        ownersSeenOnChapterReplaced = mutableListOf()
        val chapterPlayer = focus.playerFor(ListeningAudioOwner.CHAPTER)
        focus.register(
            owner = ListeningAudioOwner.CHAPTER,
            client = {
                ownersSeenOnChapterReplaced += focus.owner.value
                if (isChapterPausingOnReplace) chapterPlayer.pause()
            },
        )
        commandsByOwner = ListeningAudioOwner.entries.associateWith { mutableListOf() }
        interruptionsByOwner = ListeningAudioOwner.entries.associateWith { mutableListOf() }
        ListeningAudioOwner.entries.forEach { owner ->
            val session = focus.sessionFor(owner)
            backgroundScope.launch { session.commands.collect { commandsByOwner.getValue(owner) += it } }
            backgroundScope.launch { session.interruptions.collect { interruptionsByOwner.getValue(owner) += it } }
        }
    }
}
