package com.quare.bibleplanner.feature.episodes.presentation.helper

import com.quare.bibleplanner.core.chapterlistening.domain.episode.EpisodeListenedActions
import com.quare.bibleplanner.core.chapterlistening.domain.model.EpisodePlaybackSessionModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.EpisodePlaybackStatusModel
import com.quare.bibleplanner.core.chapterlistening.testing.FakeEpisodePlaybackController
import com.quare.bibleplanner.core.chapterlistening.testing.session
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeDownloadKeyModel
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeDownloadsModel
import com.quare.bibleplanner.core.episodes.domain.resolver.EpisodeLanguagePicker
import com.quare.bibleplanner.core.episodes.testing.ENGLISH_DURATION_SECONDS
import com.quare.bibleplanner.core.episodes.testing.episode
import com.quare.bibleplanner.core.episodes.testing.seriesProgress
import com.quare.bibleplanner.core.model.NavigationCommand
import com.quare.bibleplanner.core.model.Navigator
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.model.loginwarning.LoginWarningReason
import com.quare.bibleplanner.core.model.route.LoginWarningNavRoute
import com.quare.bibleplanner.core.model.route.PaywallEntrySource
import com.quare.bibleplanner.core.model.route.PaywallNavRoute
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsEventNames
import com.quare.bibleplanner.core.provider.analytics.domain.usecase.TrackEvent
import com.quare.bibleplanner.core.utils.locale.Language
import com.quare.bibleplanner.feature.episodes.domain.model.BookSeriesModel
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeLocaleModel
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodePlayerInputModel
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodePlayerUiEvent
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

@OptIn(ExperimentalCoroutinesApi::class)
internal class EpisodePlayerSeriesActionsTest {
    private val testDispatcher = UnconfinedTestDispatcher()
    private lateinit var actions: EpisodePlayerSeriesActions
    private lateinit var controller: FakeEpisodePlaybackController
    private lateinit var commands: MutableList<NavigationCommand>
    private lateinit var trackedEvents: MutableList<Pair<String, Map<String, Any>>>
    private lateinit var startedDownloads: MutableList<EpisodeDownloadKeyModel>
    private lateinit var cancelledDownloads: MutableList<EpisodeDownloadKeyModel>
    private lateinit var deletedDownloads: MutableList<EpisodeDownloadKeyModel>
    private lateinit var listenedMarks: MutableList<Triple<BookId, Int, Language>>
    private lateinit var notListenedMarks: MutableList<Pair<BookId, Int>>

    @Test
    fun `GIVEN a Pro user in Portuguese WHEN downloading a row THEN downloads it in Portuguese and tracks the start`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            val input = input(appLanguage = Language.PORTUGUESE_BRAZIL)

            // When
            actions.handle(
                event = EpisodePlayerUiEvent.OnDownloadClick(episodeNumber = 2),
                input = input,
                bookId = BookId.GEN,
            )

            // Then
            assertEquals(
                listOf(
                    key(
                        episode = 2,
                        language = Language.PORTUGUESE_BRAZIL,
                    ),
                ),
                startedDownloads,
            )
            assertEquals(
                listOf(
                    mapOf(
                        "book_id" to "gen",
                        "episode_number" to 2,
                        "language" to "pt-BR",
                    ),
                ),
                paramsOf(AnalyticsEventNames.EPISODE_DOWNLOAD_STARTED),
            )
        }

    @Test
    fun `GIVEN an app language the row is not recorded in WHEN downloading it THEN downloads it in English`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            val input = input(appLanguage = Language.SPANISH)

            // When
            actions.handle(
                event = EpisodePlayerUiEvent.OnDownloadClick(episodeNumber = 1),
                input = input,
                bookId = BookId.GEN,
            )

            // Then
            assertEquals(
                listOf(
                    key(
                        episode = 1,
                        language = Language.ENGLISH,
                    ),
                ),
                startedDownloads,
            )
        }

    @Test
    fun `GIVEN a signed in free user WHEN downloading the introduction THEN opens the paywall and starts nothing`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            val input = input(isPro = false)

            // When
            actions.handle(
                event = EpisodePlayerUiEvent.OnDownloadClick(episodeNumber = 0),
                input = input,
                bookId = BookId.GEN,
            )

            // Then
            assertTrue(startedDownloads.isEmpty())
            assertEquals<List<NavigationCommand>>(
                listOf(NavigationCommand.Navigate(PaywallNavRoute(PaywallEntrySource.EPISODES))),
                commands,
            )
            assertEquals(
                listOf(
                    mapOf(
                        "book_id" to "gen",
                        "episode_number" to 0,
                        "reason" to "not_pro",
                        "source" to "download",
                    ),
                ),
                paramsOf(AnalyticsEventNames.EPISODE_LOCKED),
            )
        }

    @Test
    fun `GIVEN signed out WHEN downloading a row THEN opens the paywall and the login warning`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(userId = null)
            val input = input(isPro = false)

            // When
            actions.handle(
                event = EpisodePlayerUiEvent.OnDownloadClick(episodeNumber = 2),
                input = input,
                bookId = BookId.GEN,
            )

            // Then
            assertTrue(startedDownloads.isEmpty())
            assertEquals<List<NavigationCommand>>(
                listOf(
                    NavigationCommand.Navigate(PaywallNavRoute(PaywallEntrySource.EPISODES)),
                    NavigationCommand.Navigate(LoginWarningNavRoute(LoginWarningReason.Episodes.key)),
                ),
                commands,
            )
        }

    @Test
    fun `GIVEN a number not in the series WHEN downloading it THEN neither downloads nor tracks anything`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            val input = input()

            // When
            actions.handle(
                event = EpisodePlayerUiEvent.OnDownloadClick(episodeNumber = 9),
                input = input,
                bookId = BookId.GEN,
            )

            // Then
            assertTrue(startedDownloads.isEmpty())
            assertTrue(trackedEvents.isEmpty())
            assertTrue(commands.isEmpty())
        }

    @Test
    fun `GIVEN the series not loaded WHEN downloading the episode THEN neither downloads nor tracks anything`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            val input = input(bookSeries = BookSeriesModel.Loading)

            // When
            actions.handle(
                event = EpisodePlayerUiEvent.OnDownloadClick(episodeNumber = 1),
                input = input,
                bookId = BookId.GEN,
            )

            // Then
            assertTrue(startedDownloads.isEmpty())
            assertTrue(trackedEvents.isEmpty())
        }

    @Test
    fun `GIVEN a download under way WHEN cancelling it THEN cancels the key of the row language and tracks it`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            val input = input(appLanguage = Language.PORTUGUESE_BRAZIL)

            // When
            actions.handle(
                event = EpisodePlayerUiEvent.OnCancelDownloadClick(episodeNumber = 1),
                input = input,
                bookId = BookId.GEN,
            )

            // Then
            assertEquals(
                listOf(
                    key(
                        episode = 1,
                        language = Language.PORTUGUESE_BRAZIL,
                    ),
                ),
                cancelledDownloads,
            )
            assertEquals(
                listOf(
                    mapOf(
                        "book_id" to "gen",
                        "episode_number" to 1,
                        "language" to "pt-BR",
                    ),
                ),
                paramsOf(AnalyticsEventNames.EPISODE_DOWNLOAD_CANCELLED),
            )
        }

    @Test
    fun `GIVEN a number not in the series WHEN cancelling its download THEN neither cancels nor tracks anything`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            val input = input()

            // When
            actions.handle(
                event = EpisodePlayerUiEvent.OnCancelDownloadClick(episodeNumber = 9),
                input = input,
                bookId = BookId.GEN,
            )

            // Then
            assertTrue(cancelledDownloads.isEmpty())
            assertTrue(trackedEvents.isEmpty())
        }

    @Test
    fun `GIVEN a downloaded row WHEN deleting it THEN deletes it and tracks it from the player`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            val input = input()

            // When
            actions.handle(
                event = EpisodePlayerUiEvent.OnDeleteDownloadClick(episodeNumber = 2),
                input = input,
                bookId = BookId.GEN,
            )

            // Then
            assertEquals(
                listOf(
                    key(
                        episode = 2,
                        language = Language.ENGLISH,
                    ),
                ),
                deletedDownloads,
            )
            assertEquals(
                listOf(
                    mapOf(
                        "book_id" to "gen",
                        "episode_number" to 2,
                        "language" to "en",
                        "source" to "episode_player",
                    ),
                ),
                paramsOf(AnalyticsEventNames.EPISODE_DOWNLOAD_DELETED),
            )
        }

    @Test
    fun `GIVEN a number not in the series WHEN deleting its download THEN neither deletes nor tracks anything`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            val input = input()

            // When
            actions.handle(
                event = EpisodePlayerUiEvent.OnDeleteDownloadClick(episodeNumber = 9),
                input = input,
                bookId = BookId.GEN,
            )

            // Then
            assertTrue(deletedDownloads.isEmpty())
            assertTrue(trackedEvents.isEmpty())
        }

    @Test
    fun `GIVEN the episode playing in Portuguese WHEN marking it finished THEN saves it heard in Portuguese`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(
                session = session(
                    bookId = BookId.GEN,
                    episode = 1,
                    status = EpisodePlaybackStatusModel.PLAYING,
                    language = Language.PORTUGUESE_BRAZIL,
                ),
            )
            val input = input(appLanguage = Language.ENGLISH)

            // When
            actions.handle(
                event = EpisodePlayerUiEvent.OnFinishedToggle(
                    episodeNumber = 1,
                    isFinished = true,
                ),
                input = input,
                bookId = BookId.GEN,
            )

            // Then
            assertEquals(
                listOf(
                    Triple(
                        first = BookId.GEN,
                        second = 1,
                        third = Language.PORTUGUESE_BRAZIL,
                    ),
                ),
                listenedMarks,
            )
            assertTrue(notListenedMarks.isEmpty())
            assertEquals(
                listOf(
                    mapOf(
                        "book_id" to "gen",
                        "episode_number" to 1,
                        "is_listened" to true,
                        "source" to "episode_player",
                    ),
                ),
                paramsOf(AnalyticsEventNames.EPISODE_LISTENED_TOGGLED),
            )
        }

    @Test
    fun `GIVEN another episode playing in Portuguese WHEN marking a row finished THEN saves it in the row language`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(
                session = session(
                    bookId = BookId.GEN,
                    episode = 1,
                    status = EpisodePlaybackStatusModel.PLAYING,
                    language = Language.PORTUGUESE_BRAZIL,
                ),
            )
            val input = input(appLanguage = Language.ENGLISH)

            // When
            actions.handle(
                event = EpisodePlayerUiEvent.OnFinishedToggle(
                    episodeNumber = 2,
                    isFinished = true,
                ),
                input = input,
                bookId = BookId.GEN,
            )

            // Then
            assertEquals(
                listOf(
                    Triple(
                        first = BookId.GEN,
                        second = 2,
                        third = Language.ENGLISH,
                    ),
                ),
                listenedMarks,
            )
        }

    @Test
    fun `GIVEN the same episode of another book playing WHEN marking a row finished THEN uses the row language`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(
                session = session(
                    bookId = BookId.EXO,
                    episode = 2,
                    status = EpisodePlaybackStatusModel.PLAYING,
                    language = Language.PORTUGUESE_BRAZIL,
                ),
            )
            val input = input(appLanguage = Language.ENGLISH)

            // When
            actions.handle(
                event = EpisodePlayerUiEvent.OnFinishedToggle(
                    episodeNumber = 2,
                    isFinished = true,
                ),
                input = input,
                bookId = BookId.GEN,
            )

            // Then
            assertEquals(Language.ENGLISH, listenedMarks.single().third)
        }

    @Test
    fun `GIVEN nothing playing and the app in Portuguese WHEN marking a row finished THEN saves it in Portuguese`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(session = null)
            val input = input(appLanguage = Language.PORTUGUESE_BRAZIL)

            // When
            actions.handle(
                event = EpisodePlayerUiEvent.OnFinishedToggle(
                    episodeNumber = 2,
                    isFinished = true,
                ),
                input = input,
                bookId = BookId.GEN,
            )

            // Then
            assertEquals(Language.PORTUGUESE_BRAZIL, listenedMarks.single().third)
            assertTrue(controller.seekPositions.isEmpty())
        }

    @Test
    fun `GIVEN the episode ended WHEN marking it not finished THEN clears it and seeks it back to the start`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(
                session = session(
                    bookId = BookId.GEN,
                    episode = 1,
                    status = EpisodePlaybackStatusModel.FINISHED,
                ),
            )
            val input = input()

            // When
            actions.handle(
                event = EpisodePlayerUiEvent.OnFinishedToggle(
                    episodeNumber = 1,
                    isFinished = false,
                ),
                input = input,
                bookId = BookId.GEN,
            )

            // Then
            assertEquals(listOf(BookId.GEN to 1), notListenedMarks)
            assertTrue(listenedMarks.isEmpty())
            assertEquals(listOf(Duration.ZERO), controller.seekPositions)
            assertEquals(
                listOf(
                    mapOf(
                        "book_id" to "gen",
                        "episode_number" to 1,
                        "is_listened" to false,
                        "source" to "episode_player",
                    ),
                ),
                paramsOf(AnalyticsEventNames.EPISODE_LISTENED_TOGGLED),
            )
        }

    @Test
    fun `GIVEN the episode playing midway WHEN marking it not finished THEN clears it and keeps its position`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(
                session = session(
                    bookId = BookId.GEN,
                    episode = 1,
                    status = EpisodePlaybackStatusModel.PLAYING,
                    position = 90.seconds,
                ),
            )
            val input = input()

            // When
            actions.handle(
                event = EpisodePlayerUiEvent.OnFinishedToggle(
                    episodeNumber = 1,
                    isFinished = false,
                ),
                input = input,
                bookId = BookId.GEN,
            )

            // Then
            assertEquals(listOf(BookId.GEN to 1), notListenedMarks)
            assertTrue(controller.seekPositions.isEmpty())
        }

    @Test
    fun `GIVEN the episode paused at its very end WHEN marking it not finished THEN seeks it back to the start`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(
                session = session(
                    bookId = BookId.GEN,
                    episode = 1,
                    status = EpisodePlaybackStatusModel.PAUSED,
                    position = (ENGLISH_DURATION_SECONDS - 2).seconds,
                ),
            )
            val input = input()

            // When
            actions.handle(
                event = EpisodePlayerUiEvent.OnFinishedToggle(
                    episodeNumber = 1,
                    isFinished = false,
                ),
                input = input,
                bookId = BookId.GEN,
            )

            // Then
            assertEquals(listOf(BookId.GEN to 1), notListenedMarks)
            assertEquals(listOf(Duration.ZERO), controller.seekPositions)
        }

    @Test
    fun `GIVEN another episode in the player WHEN marking a row not finished THEN clears it without seeking`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(
                session = session(
                    bookId = BookId.GEN,
                    episode = 1,
                    status = EpisodePlaybackStatusModel.PLAYING,
                ),
            )
            val input = input()

            // When
            actions.handle(
                event = EpisodePlayerUiEvent.OnFinishedToggle(
                    episodeNumber = 2,
                    isFinished = false,
                ),
                input = input,
                bookId = BookId.GEN,
            )

            // Then
            assertEquals(listOf(BookId.GEN to 2), notListenedMarks)
            assertTrue(controller.seekPositions.isEmpty())
        }

    @Test
    fun `GIVEN the save failing WHEN marking a row finished THEN tracks nothing`() = runTest(testDispatcher) {
        // Given
        prepareScenario(isSaveFailing = true)
        val input = input()

        // When
        actions.handle(
            event = EpisodePlayerUiEvent.OnFinishedToggle(
                episodeNumber = 2,
                isFinished = true,
            ),
            input = input,
            bookId = BookId.GEN,
        )

        // Then
        assertTrue(paramsOf(AnalyticsEventNames.EPISODE_LISTENED_TOGGLED).isEmpty())
    }

    @Test
    fun `GIVEN a number not in the series WHEN toggling it finished THEN neither saves nor seeks anything`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(
                session = session(
                    bookId = BookId.GEN,
                    episode = 9,
                    status = EpisodePlaybackStatusModel.PLAYING,
                ),
            )
            val input = input()

            // When
            actions.handle(
                event = EpisodePlayerUiEvent.OnFinishedToggle(
                    episodeNumber = 9,
                    isFinished = false,
                ),
                input = input,
                bookId = BookId.GEN,
            )

            // Then
            assertTrue(notListenedMarks.isEmpty())
            assertTrue(controller.seekPositions.isEmpty())
            assertTrue(trackedEvents.isEmpty())
        }

    private fun paramsOf(eventName: String): List<Map<String, Any>> = trackedEvents
        .filter { (name, _) -> name == eventName }
        .map { (_, params) -> params }

    private fun TestScope.prepareScenario(
        userId: String? = "user-1",
        session: EpisodePlaybackSessionModel? = null,
        isSaveFailing: Boolean = false,
    ) {
        val navigator = Navigator()
        controller = FakeEpisodePlaybackController()
        controller.setSession(session)
        commands = mutableListOf()
        trackedEvents = mutableListOf()
        startedDownloads = mutableListOf()
        cancelledDownloads = mutableListOf()
        deletedDownloads = mutableListOf()
        listenedMarks = mutableListOf()
        notListenedMarks = mutableListOf()
        val trackEvent = TrackEvent { name, params -> trackedEvents += name to params }
        actions = EpisodePlayerSeriesActions(
            languagePicker = EpisodeLanguagePicker(),
            downloadActions = EpisodeDownloadActions(
                accessGate = EpisodeAccessGate(
                    getAuthenticatedUserId = { userId },
                    navigator = navigator,
                    trackEvent = trackEvent,
                ),
                startEpisodeDownload = { key -> startedDownloads.add(key) },
                cancelEpisodeDownload = { key -> cancelledDownloads += key },
                deleteEpisodeDownload = { key -> deletedDownloads += key },
                deleteAllEpisodeDownloads = { error("unused") },
                trackEvent = trackEvent,
            ),
            listenedActions = EpisodeListenedActions(
                markEpisodeListened = { bookId, episode, language ->
                    if (isSaveFailing) error("disk full")
                    listenedMarks += Triple(
                        first = bookId,
                        second = episode,
                        third = language,
                    )
                },
                markEpisodeNotListened = { bookId, episode ->
                    if (isSaveFailing) error("disk full")
                    notListenedMarks += bookId to episode
                },
                trackEvent = trackEvent,
            ),
            playbackController = controller,
        )
        backgroundScope.launch { navigator.commands.collect { command -> commands += command } }
    }
}

private fun key(
    episode: Int,
    language: Language,
): EpisodeDownloadKeyModel = EpisodeDownloadKeyModel(
    bookId = BookId.GEN,
    episode = episode,
    language = language,
)

private fun input(
    isPro: Boolean = true,
    appLanguage: Language = Language.ENGLISH,
    bookSeries: BookSeriesModel? = null,
): EpisodePlayerInputModel = EpisodePlayerInputModel(
    bookSeries = bookSeries ?: BookSeriesModel.Loaded(
        seriesProgress(
            bookId = BookId.GEN,
            episodes = listOf(
                episode(
                    number = 0,
                    chapters = null,
                ),
                episode(number = 1),
                episode(number = 2),
            ),
        ),
    ),
    locale = EpisodeLocaleModel(
        language = appLanguage,
        bookNames = mapOf(BookId.GEN to "Genesis"),
    ),
    isPro = isPro,
    celebratedEpisodeCount = null,
    downloads = EpisodeDownloadsModel(
        isSupported = true,
        downloads = emptyList(),
        progressByKey = emptyMap(),
    ),
)
