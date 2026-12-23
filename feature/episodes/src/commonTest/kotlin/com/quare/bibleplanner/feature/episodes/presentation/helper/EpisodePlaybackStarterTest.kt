package com.quare.bibleplanner.feature.episodes.presentation.helper

import com.quare.bibleplanner.core.chapterlistening.domain.episode.EpisodePlaybackStarter
import com.quare.bibleplanner.core.chapterlistening.domain.model.EpisodePlaybackRequestModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.EpisodePlaybackSessionModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.EpisodePlaybackStatusModel
import com.quare.bibleplanner.core.episodes.domain.resolver.EpisodeLanguagePicker
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.utils.locale.Language
import com.quare.bibleplanner.feature.episodes.ENGLISH_DURATION_SECONDS
import com.quare.bibleplanner.feature.episodes.FakeEpisodePlaybackController
import com.quare.bibleplanner.feature.episodes.PORTUGUESE_DURATION_SECONDS
import com.quare.bibleplanner.feature.episodes.episode
import com.quare.bibleplanner.feature.episodes.session
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.seconds

internal class EpisodePlaybackStarterTest {
    private lateinit var starter: EpisodePlaybackStarter
    private lateinit var controller: FakeEpisodePlaybackController
    private lateinit var trackedEvents: MutableList<Pair<String, Map<String, Any>>>

    @Test
    fun `GIVEN a share link start WHEN starting the episode at it THEN starts there in the link language`() {
        // Given
        prepareScenario(session = null)

        // When
        val isStarted = starter.startAt(
            bookId = BookId.GEN,
            seriesTitle = "Genesis",
            episode = episode(2),
            appLanguage = Language.ENGLISH,
            preferredLanguage = Language.PORTUGUESE_BRAZIL,
            position = 90.seconds,
        )

        // Then
        assertTrue(isStarted)
        assertEquals(
            Language.PORTUGUESE_BRAZIL to 90.seconds,
            controller.startedRequests.single().let { request -> request.language to request.startPosition },
        )
    }

    @Test
    fun `GIVEN a start past the end of the take WHEN starting the episode at it THEN starts where it stopped`() {
        // Given
        prepareScenario(session = null)

        // When
        starter.startAt(
            bookId = BookId.GEN,
            seriesTitle = "Genesis",
            episode = episode(2),
            appLanguage = Language.ENGLISH,
            preferredLanguage = null,
            position = (ENGLISH_DURATION_SECONDS + 1).seconds,
        )

        // Then
        assertEquals(null, controller.startedRequests.single().startPosition)
    }

    @Test
    fun `GIVEN a paused an ended and another episode WHEN asking which is loaded THEN only the paused one is`() {
        // Given
        prepareScenario(
            session = session(
                bookId = BookId.GEN,
                episode = 2,
                status = EpisodePlaybackStatusModel.PAUSED,
            ),
        )

        // When
        val isPausedLoaded = starter.isLoaded(
            bookId = BookId.GEN,
            episode = episode(2),
        )
        val isOtherLoaded = starter.isLoaded(
            bookId = BookId.GEN,
            episode = episode(3),
        )
        controller.setSession(
            session(
                bookId = BookId.GEN,
                episode = 2,
                status = EpisodePlaybackStatusModel.FINISHED,
            ),
        )
        val isEndedLoaded = starter.isLoaded(
            bookId = BookId.GEN,
            episode = episode(2),
        )

        // Then
        assertEquals(listOf(true, false, false), listOf(isPausedLoaded, isOtherLoaded, isEndedLoaded))
    }

    @Test
    fun `GIVEN progress saved in another language WHEN continuing THEN starts in that language`() {
        // Given
        prepareScenario(session = null)

        // When
        starter.start(
            bookId = BookId.GEN,
            seriesTitle = "Genesis",
            episode = episode(2),
            appLanguage = Language.PORTUGUESE_BRAZIL,
            preferredLanguage = Language.ENGLISH,
        )

        // Then
        assertEquals(Language.ENGLISH, controller.startedRequests.single().language)
    }

    @Test
    fun `GIVEN nothing playing WHEN starting an episode THEN starts it in the app language from where it stopped`() {
        // Given
        prepareScenario(session = null)

        // When
        val isStarted = starter.start(
            bookId = BookId.GEN,
            seriesTitle = "Genesis",
            episode = episode(2),
            appLanguage = Language.PORTUGUESE_BRAZIL,
            preferredLanguage = null,
        )

        // Then
        assertTrue(isStarted)
        assertEquals(
            listOf(
                EpisodePlaybackRequestModel(
                    bookId = BookId.GEN,
                    episode = 2,
                    language = Language.PORTUGUESE_BRAZIL,
                    title = "Episodio 2",
                    seriesTitle = "Genesis",
                    duration = PORTUGUESE_DURATION_SECONDS.seconds,
                    startPosition = null,
                    media = null,
                    shouldPlay = true,
                ),
            ),
            controller.startedRequests,
        )
        assertTrue(trackedEvents.isEmpty())
    }

    @Test
    fun `GIVEN an episode without the app language WHEN starting it THEN starts it in English`() {
        // Given
        prepareScenario(session = null)

        // When
        starter.start(
            bookId = BookId.GEN,
            seriesTitle = "Genesis",
            episode = episode(2),
            appLanguage = Language.SPANISH,
            preferredLanguage = null,
        )

        // Then
        assertEquals(
            EpisodePlaybackRequestModel(
                bookId = BookId.GEN,
                episode = 2,
                language = Language.ENGLISH,
                title = "Episode 2",
                seriesTitle = "Genesis",
                duration = ENGLISH_DURATION_SECONDS.seconds,
                startPosition = null,
                media = null,
                shouldPlay = true,
            ),
            controller.startedRequests.single(),
        )
    }

    @Test
    fun `GIVEN an episode with no language WHEN starting it THEN starts nothing`() {
        // Given
        prepareScenario(session = null)

        // When
        val isStarted = starter.start(
            bookId = BookId.GEN,
            seriesTitle = "Genesis",
            episode = episode(
                number = 2,
                languages = emptyMap(),
            ),
            appLanguage = Language.ENGLISH,
            preferredLanguage = null,
        )

        // Then
        assertFalse(isStarted)
        assertTrue(controller.startedRequests.isEmpty())
    }

    @Test
    fun `GIVEN the episode playing WHEN starting it again THEN keeps it playing untracked`() {
        // Given
        prepareScenario(
            session = session(
                bookId = BookId.GEN,
                episode = 2,
                status = EpisodePlaybackStatusModel.PLAYING,
            ),
        )

        // When
        val isInPlayer = starter.start(
            bookId = BookId.GEN,
            seriesTitle = "Genesis",
            episode = episode(2),
            appLanguage = Language.ENGLISH,
            preferredLanguage = null,
        )

        // Then
        assertTrue(isInPlayer)
        assertEquals(0, controller.toggleCount)
        assertTrue(controller.startedRequests.isEmpty())
        assertTrue(trackedEvents.isEmpty())
    }

    @Test
    fun `GIVEN the episode preparing WHEN starting it again THEN leaves it loading`() {
        // Given
        prepareScenario(
            session = session(
                bookId = BookId.GEN,
                episode = 2,
                status = EpisodePlaybackStatusModel.PREPARING,
            ),
        )

        // When
        val isInPlayer = starter.start(
            bookId = BookId.GEN,
            seriesTitle = "Genesis",
            episode = episode(2),
            appLanguage = Language.ENGLISH,
            preferredLanguage = null,
        )

        // Then
        assertTrue(isInPlayer)
        assertEquals(0, controller.toggleCount)
        assertTrue(trackedEvents.isEmpty())
    }

    @Test
    fun `GIVEN no player screen and the episode playing WHEN starting it again THEN pauses it and tracks the toggle`() {
        // Given
        prepareScenario(
            session = session(
                bookId = BookId.GEN,
                episode = 2,
                status = EpisodePlaybackStatusModel.PLAYING,
            ),
            isPlayerScreenAvailable = false,
        )

        // When
        val isPlaying = starter.start(
            bookId = BookId.GEN,
            seriesTitle = "Genesis",
            episode = episode(2),
            appLanguage = Language.ENGLISH,
            preferredLanguage = null,
        )

        // Then
        assertFalse(isPlaying)
        assertEquals(1, controller.toggleCount)
        assertTrue(controller.startedRequests.isEmpty())
        assertEquals(
            listOf(
                "episode_playback_toggled" to mapOf<String, Any>(
                    "book_id" to "gen",
                    "episode_number" to 2,
                    "is_playing" to false,
                ),
            ),
            trackedEvents,
        )
    }

    @Test
    fun `GIVEN no player screen and the episode preparing WHEN starting it again THEN toggles it to not playing`() {
        // Given
        prepareScenario(
            session = session(
                bookId = BookId.GEN,
                episode = 2,
                status = EpisodePlaybackStatusModel.PREPARING,
            ),
            isPlayerScreenAvailable = false,
        )

        // When
        starter.start(
            bookId = BookId.GEN,
            seriesTitle = "Genesis",
            episode = episode(2),
            appLanguage = Language.ENGLISH,
            preferredLanguage = null,
        )

        // Then
        assertEquals(1, controller.toggleCount)
        assertEquals(false, trackedEvents.single().second["is_playing"])
    }

    @Test
    fun `GIVEN no player screen and the episode paused WHEN starting it again THEN resumes it`() {
        // Given
        prepareScenario(
            session = session(
                bookId = BookId.GEN,
                episode = 2,
                status = EpisodePlaybackStatusModel.PAUSED,
            ),
            isPlayerScreenAvailable = false,
        )

        // When
        val isPlaying = starter.start(
            bookId = BookId.GEN,
            seriesTitle = "Genesis",
            episode = episode(2),
            appLanguage = Language.ENGLISH,
            preferredLanguage = null,
        )

        // Then
        assertTrue(isPlaying)
        assertEquals(1, controller.toggleCount)
    }

    @Test
    fun `GIVEN the episode paused WHEN starting it again THEN resumes it and tracks it as playing`() {
        // Given
        prepareScenario(
            session = session(
                bookId = BookId.GEN,
                episode = 2,
                status = EpisodePlaybackStatusModel.PAUSED,
            ),
        )

        // When
        starter.start(
            bookId = BookId.GEN,
            seriesTitle = "Genesis",
            episode = episode(2),
            appLanguage = Language.ENGLISH,
            preferredLanguage = null,
        )

        // Then
        assertEquals(1, controller.toggleCount)
        assertTrue(controller.startedRequests.isEmpty())
        assertEquals(true, trackedEvents.single().second["is_playing"])
    }

    @Test
    fun `GIVEN the episode interrupted WHEN starting it again THEN resumes it`() {
        // Given
        prepareScenario(
            session = session(
                bookId = BookId.GEN,
                episode = 2,
                status = EpisodePlaybackStatusModel.INTERRUPTED,
            ),
        )

        // When
        starter.start(
            bookId = BookId.GEN,
            seriesTitle = "Genesis",
            episode = episode(2),
            appLanguage = Language.ENGLISH,
            preferredLanguage = null,
        )

        // Then
        assertEquals(1, controller.toggleCount)
        assertEquals(true, trackedEvents.single().second["is_playing"])
    }

    @Test
    fun `GIVEN the episode finished WHEN starting it again THEN starts it anew`() {
        // Given
        prepareScenario(
            session = session(
                bookId = BookId.GEN,
                episode = 2,
                status = EpisodePlaybackStatusModel.FINISHED,
            ),
        )

        // When
        val isStarted = starter.start(
            bookId = BookId.GEN,
            seriesTitle = "Genesis",
            episode = episode(2),
            appLanguage = Language.ENGLISH,
            preferredLanguage = null,
        )

        // Then
        assertTrue(isStarted)
        assertEquals(0, controller.toggleCount)
        assertEquals(1, controller.startedRequests.size)
    }

    @Test
    fun `GIVEN the episode unavailable WHEN starting it again THEN starts it anew`() {
        // Given
        prepareScenario(
            session = session(
                bookId = BookId.GEN,
                episode = 2,
                status = EpisodePlaybackStatusModel.UNAVAILABLE,
            ),
        )

        // When
        val isStarted = starter.start(
            bookId = BookId.GEN,
            seriesTitle = "Genesis",
            episode = episode(2),
            appLanguage = Language.ENGLISH,
            preferredLanguage = null,
        )

        // Then
        assertTrue(isStarted)
        assertEquals(0, controller.toggleCount)
    }

    @Test
    fun `GIVEN another episode of the book playing WHEN starting an episode THEN starts the new one`() {
        // Given
        prepareScenario(
            session = session(
                bookId = BookId.GEN,
                episode = 1,
                status = EpisodePlaybackStatusModel.PLAYING,
            ),
        )

        // When
        val isStarted = starter.start(
            bookId = BookId.GEN,
            seriesTitle = "Genesis",
            episode = episode(2),
            appLanguage = Language.ENGLISH,
            preferredLanguage = null,
        )

        // Then
        assertTrue(isStarted)
        assertEquals(0, controller.toggleCount)
        assertEquals(2, controller.startedRequests.single().episode)
    }

    @Test
    fun `GIVEN the same episode number of another book playing WHEN starting an episode THEN starts the new one`() {
        // Given
        prepareScenario(
            session = session(
                bookId = BookId.EXO,
                episode = 2,
                status = EpisodePlaybackStatusModel.PLAYING,
            ),
        )

        // When
        val isStarted = starter.start(
            bookId = BookId.GEN,
            seriesTitle = "Genesis",
            episode = episode(2),
            appLanguage = Language.ENGLISH,
            preferredLanguage = null,
        )

        // Then
        assertTrue(isStarted)
        assertEquals(0, controller.toggleCount)
        assertEquals(BookId.GEN, controller.startedRequests.single().bookId)
    }

    private fun prepareScenario(
        session: EpisodePlaybackSessionModel?,
        isPlayerScreenAvailable: Boolean = true,
    ) {
        controller = FakeEpisodePlaybackController()
        controller.setSession(session)
        trackedEvents = mutableListOf()
        starter = EpisodePlaybackStarter(
            playbackController = controller,
            languagePicker = EpisodeLanguagePicker(),
            isPlayerScreenAvailable = { isPlayerScreenAvailable },
            trackEvent = { name, params -> trackedEvents += name to params },
        )
    }
}
