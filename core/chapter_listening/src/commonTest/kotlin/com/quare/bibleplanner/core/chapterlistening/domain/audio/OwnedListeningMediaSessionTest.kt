package com.quare.bibleplanner.core.chapterlistening.domain.audio

import com.quare.bibleplanner.core.chapterlistening.domain.controller.FakeChapterAudioPlayer
import com.quare.bibleplanner.core.chapterlistening.domain.controller.FakeListeningMediaSession
import com.quare.bibleplanner.core.chapterlistening.domain.model.ListeningTimeModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.NowPlayingModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.NowPlayingNavigationModel
import com.quare.bibleplanner.core.chapterlistening.domain.service.ListeningMediaSession
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.seconds

@OptIn(ExperimentalCoroutinesApi::class)
internal class OwnedListeningMediaSessionTest {
    private val testDispatcher = UnconfinedTestDispatcher()
    private val chapterNowPlaying = NowPlayingModel(
        chapterTitle = "Genesis 1",
        subtitle = "ACF",
        verseNumber = 1,
        artwork = null,
        navigation = NowPlayingNavigationModel.Tracks,
        time = ListeningTimeModel(
            elapsed = 2.seconds,
            total = 30.seconds,
        ),
        isAudioLoaded = true,
        isPlaying = true,
    )

    private lateinit var focus: ListeningAudioFocus
    private lateinit var mediaSession: FakeListeningMediaSession
    private lateinit var chapterSession: ListeningMediaSession
    private lateinit var episodeSession: ListeningMediaSession

    @Test
    fun `GIVEN the episode owns the focus WHEN the chapter requests activation THEN claims the focus and activates`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(owner = ListeningAudioOwner.EPISODE)

            // When
            val isActive = chapterSession.requestActivation()

            // Then
            assertTrue(isActive)
            assertEquals(1, mediaSession.activationCount)
            assertEquals(ListeningAudioOwner.CHAPTER, focus.owner.value)
        }

    @Test
    fun `GIVEN a session that cannot activate WHEN the chapter requests activation THEN returns its refusal`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(
                owner = null,
                canActivate = false,
            )

            // When
            val isActive = chapterSession.requestActivation()

            // Then
            assertFalse(isActive)
            assertEquals(1, mediaSession.activationCount)
        }

    @Test
    fun `GIVEN the chapter owns the focus WHEN it updates its now playing THEN the session shows it`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(owner = ListeningAudioOwner.CHAPTER)

            // When
            chapterSession.update(chapterNowPlaying)

            // Then
            assertEquals(listOf(chapterNowPlaying), mediaSession.updates)
        }

    @Test
    fun `GIVEN the episode owns the focus WHEN the chapter updates its now playing THEN the session ignores it`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(owner = ListeningAudioOwner.EPISODE)

            // When
            chapterSession.update(chapterNowPlaying)

            // Then
            assertTrue(mediaSession.updates.isEmpty())
        }

    @Test
    fun `GIVEN the episode owns the focus WHEN the chapter deactivates THEN the session stays active and owned`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(owner = ListeningAudioOwner.EPISODE)

            // When
            chapterSession.deactivate()

            // Then
            assertEquals(0, mediaSession.deactivationCount)
            assertEquals(ListeningAudioOwner.EPISODE, focus.owner.value)
        }

    @Test
    fun `GIVEN the chapter owns the focus WHEN it deactivates THEN deactivates the session and frees the focus`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(owner = ListeningAudioOwner.CHAPTER)

            // When
            chapterSession.deactivate()

            // Then
            assertEquals(1, mediaSession.deactivationCount)
            assertNull(focus.owner.value)
        }

    @Test
    fun `GIVEN the chapter deactivated after a now playing WHEN it claims the focus again THEN publishes nothing`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(owner = ListeningAudioOwner.CHAPTER)
            chapterSession.update(chapterNowPlaying)
            chapterSession.deactivate()
            episodeSession.requestActivation()

            // When
            focus.claim(ListeningAudioOwner.CHAPTER)

            // Then
            assertEquals(listOf(chapterNowPlaying), mediaSession.updates)
        }

    @Test
    fun `GIVEN nobody owns the focus WHEN the chapter updates its now playing THEN the session shows it`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(owner = null)

            // When
            chapterSession.update(chapterNowPlaying)

            // Then
            assertEquals(listOf(chapterNowPlaying), mediaSession.updates)
        }

    @Test
    fun `GIVEN nobody owns the focus WHEN the chapter deactivates THEN deactivates the session`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(owner = null)

            // When
            chapterSession.deactivate()

            // Then
            assertEquals(1, mediaSession.deactivationCount)
        }

    @Test
    fun `GIVEN the episode owns the focus WHEN the chapter activation is refused THEN the episode keeps the focus`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(
                owner = ListeningAudioOwner.EPISODE,
                canActivate = false,
            )

            // When
            chapterSession.requestActivation()

            // Then
            assertEquals(ListeningAudioOwner.EPISODE, focus.owner.value)
        }

    @Test
    fun `GIVEN the chapter showed first WHEN the episode updates and deactivates THEN the chapter keeps it`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(owner = null)
            chapterSession.update(chapterNowPlaying)
            val episodeNowPlaying = chapterNowPlaying.copy(chapterTitle = "Genesis episode 1")

            // When
            episodeSession.update(episodeNowPlaying)
            episodeSession.deactivate()

            // Then
            assertEquals(listOf(chapterNowPlaying), mediaSession.updates)
            assertEquals(0, mediaSession.deactivationCount)
        }

    @Test
    fun `GIVEN the chapter updates while it is being replaced WHEN the episode claims THEN that update is not shown`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(owner = ListeningAudioOwner.CHAPTER)
            focus.register(
                owner = ListeningAudioOwner.CHAPTER,
                client = { chapterSession.update(chapterNowPlaying) },
            )

            // When
            focus.claim(ListeningAudioOwner.EPISODE)

            // Then
            assertTrue(mediaSession.updates.isEmpty())
        }

    @Test
    fun `GIVEN an owner WHEN asking for its session twice THEN gets the same view`() = runTest(testDispatcher) {
        // Given
        prepareScenario(owner = null)

        // When
        val again = focus.sessionFor(ListeningAudioOwner.CHAPTER)

        // Then
        assertSame(chapterSession, again)
        assertSame(focus.playerFor(ListeningAudioOwner.CHAPTER), focus.playerFor(ListeningAudioOwner.CHAPTER))
    }

    private fun TestScope.prepareScenario(
        owner: ListeningAudioOwner?,
        canActivate: Boolean = true,
    ) {
        mediaSession = FakeListeningMediaSession(canActivate)
        focus = ListeningAudioFocus(
            audioPlayer = FakeChapterAudioPlayer(),
            mediaSession = mediaSession,
            scope = backgroundScope,
        )
        chapterSession = focus.sessionFor(ListeningAudioOwner.CHAPTER)
        episodeSession = focus.sessionFor(ListeningAudioOwner.EPISODE)
        owner?.let(focus::claim)
    }
}
