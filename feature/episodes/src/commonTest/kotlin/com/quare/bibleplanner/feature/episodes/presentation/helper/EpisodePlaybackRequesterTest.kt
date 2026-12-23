package com.quare.bibleplanner.feature.episodes.presentation.helper

import com.quare.bibleplanner.core.chapterlistening.domain.episode.EpisodePlaybackStarter
import com.quare.bibleplanner.core.chapterlistening.domain.model.EpisodePlaybackSessionModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.EpisodePlaybackStatusModel
import com.quare.bibleplanner.core.chapterlistening.testing.FakeEpisodePlaybackController
import com.quare.bibleplanner.core.chapterlistening.testing.session
import com.quare.bibleplanner.core.episodes.domain.resolver.ContinueEpisodeSelector
import com.quare.bibleplanner.core.episodes.domain.resolver.EpisodeLanguagePicker
import com.quare.bibleplanner.core.episodes.testing.episode
import com.quare.bibleplanner.core.episodes.testing.progress
import com.quare.bibleplanner.core.episodes.testing.seriesProgress
import com.quare.bibleplanner.core.model.NavigationCommand
import com.quare.bibleplanner.core.model.Navigator
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.model.route.EpisodePlayerNavRoute
import com.quare.bibleplanner.core.model.route.PaywallEntrySource
import com.quare.bibleplanner.core.model.route.PaywallNavRoute
import com.quare.bibleplanner.core.provider.analytics.domain.usecase.TrackEvent
import com.quare.bibleplanner.core.utils.locale.Language
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeLocaleModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
internal class EpisodePlaybackRequesterTest {
    private val testDispatcher = UnconfinedTestDispatcher()
    private val locale = EpisodeLocaleModel(
        language = Language.ENGLISH,
        bookNames = mapOf(BookId.GEN to "Genesis"),
    )
    private val genesisSeries = seriesProgress(
        bookId = BookId.GEN,
        episodes = listOf(episode(0), episode(1), episode(2)),
        progress = listOf(
            progress(
                episode = 2,
                positionSeconds = 30.0,
                updatedAtEpochMillis = 10,
            ),
        ),
    )
    private lateinit var requester: EpisodePlaybackRequester
    private lateinit var controller: FakeEpisodePlaybackController
    private lateinit var commands: MutableList<NavigationCommand>
    private lateinit var trackedEvents: MutableList<Pair<String, Map<String, Any>>>

    @Test
    fun `GIVEN an unlocked episode WHEN requesting it THEN starts it and opens its player which watches it`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()

            // When
            val isStarted = requester.requestPlayback(
                bookId = BookId.GEN,
                episode = episode(0),
                isPro = false,
                locale = locale,
                preferredLanguage = null,
            )

            // Then
            assertFalse(isStarted)
            assertEquals("Genesis", controller.startedRequests.single().seriesTitle)
            assertEquals(
                listOf<NavigationCommand>(
                    NavigationCommand.NavigateOrPopTo(
                        EpisodePlayerNavRoute(
                            bookId = "GEN",
                            episodeNumber = 0,
                        ),
                    ),
                ),
                commands,
            )
        }

    @Test
    fun `GIVEN no player screen WHEN requesting an unlocked episode THEN starts it without opening a player`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(isPlayerScreenAvailable = false)

            // When
            val isStarted = requester.requestPlayback(
                bookId = BookId.GEN,
                episode = episode(0),
                isPro = false,
                locale = locale,
                preferredLanguage = null,
            )

            // Then
            assertTrue(isStarted)
            assertEquals(1, controller.startedRequests.size)
            assertTrue(commands.isEmpty())
        }

    @Test
    fun `GIVEN no player screen and the episode playing WHEN requesting it THEN pauses it in place`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(
                session = session(
                    bookId = BookId.GEN,
                    episode = 0,
                    status = EpisodePlaybackStatusModel.PLAYING,
                ),
                isPlayerScreenAvailable = false,
            )

            // When
            val isPlaying = requester.requestPlayback(
                bookId = BookId.GEN,
                episode = episode(0),
                isPro = false,
                locale = locale,
                preferredLanguage = null,
            )

            // Then
            assertFalse(isPlaying)
            assertEquals(1, controller.toggleCount)
            assertTrue(commands.isEmpty())
        }

    @Test
    fun `GIVEN a book without a localized name WHEN requesting playback THEN titles the series after the book id`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()

            // When
            requester.requestPlayback(
                bookId = BookId.EXO,
                episode = episode(0),
                isPro = false,
                locale = locale,
                preferredLanguage = null,
            )

            // Then
            assertEquals("EXO", controller.startedRequests.single().seriesTitle)
        }

    @Test
    fun `GIVEN a locked episode WHEN requesting playback THEN opens the paywall and does not play`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()

            // When
            val isStarted = requester.requestPlayback(
                bookId = BookId.GEN,
                episode = episode(1),
                isPro = false,
                locale = locale,
                preferredLanguage = null,
            )

            // Then
            assertFalse(isStarted)
            assertTrue(controller.startedRequests.isEmpty())
            assertEquals(
                listOf<NavigationCommand>(NavigationCommand.Navigate(PaywallNavRoute(PaywallEntrySource.EPISODES))),
                commands,
            )
        }

    @Test
    fun `GIVEN the episode already playing WHEN requesting playback THEN keeps it playing and shows its player`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(
                session = session(
                    bookId = BookId.GEN,
                    episode = 0,
                    status = EpisodePlaybackStatusModel.PLAYING,
                ),
            )

            // When
            val isInPlayer = requester.requestPlayback(
                bookId = BookId.GEN,
                episode = episode(0),
                isPro = false,
                locale = locale,
                preferredLanguage = null,
            )

            // Then
            assertFalse(isInPlayer)
            assertEquals(0, controller.toggleCount)
            assertEquals(
                listOf<NavigationCommand>(
                    NavigationCommand.NavigateOrPopTo(
                        EpisodePlayerNavRoute(
                            bookId = "GEN",
                            episodeNumber = 0,
                        ),
                    ),
                ),
                commands,
            )
        }

    @Test
    fun `GIVEN no player screen and an episode to continue WHEN continuing THEN tracks the click and starts it`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(isPlayerScreenAvailable = false)

            // When
            val started = requester.requestContinuePlayback(
                seriesProgress = listOf(genesisSeries),
                isPro = { true },
                locale = locale,
                source = "episodes_tab",
            )

            // Then
            assertEquals(episode(2), started?.episode)
            assertEquals(2, controller.startedRequests.single().episode)
            assertEquals(
                listOf(
                    "episode_series_continue_clicked" to mapOf<String, Any>(
                        "book_id" to "gen",
                        "episode_number" to 2,
                        "source" to "episodes_tab",
                    ),
                ),
                trackedEvents,
            )
        }

    @Test
    fun `GIVEN an episode to continue WHEN continuing THEN starts it and opens its player instead of returning it`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()

            // When
            val started = requester.requestContinuePlayback(
                seriesProgress = listOf(genesisSeries),
                isPro = { true },
                locale = locale,
                source = "episodes_tab",
            )

            // Then
            assertNull(started)
            assertEquals(2, controller.startedRequests.single().episode)
            assertEquals(
                listOf<NavigationCommand>(
                    NavigationCommand.NavigateOrPopTo(
                        EpisodePlayerNavRoute(
                            bookId = "GEN",
                            episodeNumber = 2,
                        ),
                    ),
                ),
                commands,
            )
        }

    @Test
    fun `GIVEN nothing to continue WHEN requesting continue playback THEN does nothing`() = runTest(testDispatcher) {
        // Given
        prepareScenario()

        // When
        val started = requester.requestContinuePlayback(
            seriesProgress = emptyList(),
            isPro = { true },
            locale = locale,
            source = "episodes_tab",
        )

        // Then
        assertNull(started)
        assertTrue(trackedEvents.isEmpty())
        assertTrue(controller.startedRequests.isEmpty())
    }

    @Test
    fun `GIVEN a locked episode to continue WHEN requesting continue playback THEN tracks both and returns null`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()

            // When
            val started = requester.requestContinuePlayback(
                seriesProgress = listOf(genesisSeries),
                isPro = { false },
                locale = locale,
                source = "book_details",
            )

            // Then
            assertNull(started)
            assertEquals(
                listOf("episode_series_continue_clicked", "episode_locked"),
                trackedEvents.map { (name, _) -> name },
            )
            assertTrue(controller.startedRequests.isEmpty())
        }

    @Test
    fun `GIVEN no player screen and the episode to continue paused WHEN continuing THEN resumes and returns it`() =
        runTest(testDispatcher) {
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
            val started = requester.requestContinuePlayback(
                seriesProgress = listOf(genesisSeries),
                isPro = { true },
                locale = locale,
                source = "episode_series",
            )

            // Then
            assertEquals(2, started?.episode?.number)
            assertEquals(1, controller.toggleCount)
        }

    private fun TestScope.prepareScenario(
        session: EpisodePlaybackSessionModel? = null,
        isPlayerScreenAvailable: Boolean = true,
    ) {
        val navigator = Navigator()
        commands = mutableListOf()
        trackedEvents = mutableListOf()
        controller = FakeEpisodePlaybackController()
        controller.setSession(session)
        val trackEvent = TrackEvent { name, params -> trackedEvents += name to params }
        requester = EpisodePlaybackRequester(
            accessGate = EpisodeAccessGate(
                getAuthenticatedUserId = { "user-1" },
                navigator = navigator,
                trackEvent = trackEvent,
            ),
            playbackStarter = EpisodePlaybackStarter(
                playbackController = controller,
                languagePicker = EpisodeLanguagePicker(),
                isPlayerScreenAvailable = { isPlayerScreenAvailable },
                trackEvent = trackEvent,
            ),
            continueSelector = ContinueEpisodeSelector(),
            navigator = navigator,
            isPlayerScreenAvailable = { isPlayerScreenAvailable },
            trackEvent = trackEvent,
        )
        backgroundScope.launch { navigator.commands.collect { command -> commands += command } }
    }
}
