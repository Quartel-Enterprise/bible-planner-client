package com.quare.bibleplanner.feature.episodes.presentation.helper

import androidx.navigation3.runtime.NavKey
import com.quare.bibleplanner.core.chapterlistening.domain.episode.EpisodePlaybackStarter
import com.quare.bibleplanner.core.chapterlistening.domain.model.EpisodePlaybackSessionModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.EpisodePlaybackStatusModel
import com.quare.bibleplanner.core.chapterlistening.testing.FakeEpisodePlaybackController
import com.quare.bibleplanner.core.chapterlistening.testing.session
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeFailureModel
import com.quare.bibleplanner.core.episodes.domain.resolver.EpisodeLanguagePicker
import com.quare.bibleplanner.core.episodes.testing.episode
import com.quare.bibleplanner.core.episodes.testing.seriesProgress
import com.quare.bibleplanner.core.model.NavigationCommand
import com.quare.bibleplanner.core.model.Navigator
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.model.navigation.AppBackStack
import com.quare.bibleplanner.core.model.navigation.MainTabRequests
import com.quare.bibleplanner.core.model.route.EpisodePlayerNavRoute
import com.quare.bibleplanner.core.model.route.MainNavRoute
import com.quare.bibleplanner.core.model.route.MainNavRouteDestination
import com.quare.bibleplanner.core.model.route.PaywallEntrySource
import com.quare.bibleplanner.core.model.route.PaywallNavRoute
import com.quare.bibleplanner.core.presentation.snackbar.AppSnackbarController
import com.quare.bibleplanner.core.presentation.snackbar.AppSnackbarMessage
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsEventNames
import com.quare.bibleplanner.core.provider.analytics.domain.usecase.TrackEvent
import com.quare.bibleplanner.core.user.domain.usecase.AwaitSessionRestored
import com.quare.bibleplanner.core.utils.coroutines.ApplicationScope
import com.quare.bibleplanner.core.utils.locale.Language
import com.quare.bibleplanner.feature.episodes.domain.model.BookSeriesModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.seconds

@OptIn(ExperimentalCoroutinesApi::class)
internal class EpisodeShareLinkOpenerTest {
    private val testDispatcher = UnconfinedTestDispatcher()
    private val accessWaitPast = 11.seconds
    private val genesis = BookSeriesModel.Loaded(
        seriesProgress(
            bookId = BookId.GEN,
            episodes = listOf(episode(0), episode(1)),
        ),
    )
    private lateinit var opener: EpisodeShareLinkOpener
    private lateinit var controller: FakeEpisodePlaybackController
    private lateinit var commands: MutableList<NavigationCommand>
    private lateinit var tabs: MutableList<MainNavRouteDestination>
    private lateinit var messages: MutableList<AppSnackbarMessage>
    private lateinit var trackedEvents: MutableList<Pair<String, Map<String, Any>>>

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `GIVEN an address that is no episode link WHEN opening it THEN leaves it to the other links of the app`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()

            // When
            val isOpened = opener.open("bibleplanner://auth-callback#access_token=x")

            // Then
            assertFalse(isOpened)
            assertTrue(commands.isEmpty())
            assertTrue(trackedEvents.isEmpty())
        }

    @Test
    fun `GIVEN a Pro user WHEN opening a link THEN starts the episode at its point and opens its player`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(isPro = true)

            // When
            val isOpened = opener.open("https://www.bibleplanner.app/e/genesis/1?t=90&lang=pt-BR")

            // Then
            assertTrue(isOpened)
            assertEquals(
                listOf(Language.PORTUGUESE_BRAZIL to 90.seconds),
                controller.startedRequests.map { request -> request.language to request.startPosition },
            )
            assertEquals<List<NavigationCommand>>(
                listOf(NavigationCommand.NavigateOrPopTo(playerRoute(episodeNumber = 1))),
                commands,
            )
            assertEquals<List<Pair<String, Map<String, Any>>>>(
                listOf(
                    AnalyticsEventNames.EPISODE_LINK_OPENED to mapOf(
                        "result" to "played",
                        "book_id" to "gen",
                        "episode_number" to 1,
                    ),
                ),
                trackedEvents,
            )
        }

    @Test
    fun `GIVEN the subscription not known WHEN opening a link to the free introduction THEN plays it`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(isProFlow = emptyFlow())

            // When
            opener.open("https://www.bibleplanner.app/e/genesis/0")

            // Then
            assertEquals(listOf(0), controller.startedRequests.map { request -> request.episode })
        }

    @Test
    fun `GIVEN a free user WHEN opening a link to a Pro episode THEN opens the paywall and plays nothing`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(isPro = false)

            // When
            opener.open("https://www.bibleplanner.app/e/genesis/1")

            // Then
            assertTrue(controller.startedRequests.isEmpty())
            assertEquals<List<NavigationCommand>>(
                listOf(NavigationCommand.Navigate(PaywallNavRoute(PaywallEntrySource.EPISODES))),
                commands,
            )
            assertEquals("locked", resultOf(AnalyticsEventNames.EPISODE_LINK_OPENED))
        }

    @Test
    fun `GIVEN the episode already loaded WHEN opening its link THEN only moves it to the link point`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(
                isPro = true,
                session = session(
                    bookId = BookId.GEN,
                    episode = 1,
                    status = EpisodePlaybackStatusModel.PAUSED,
                ),
            )

            // When
            opener.open("https://www.bibleplanner.app/e/genesis/1?t=90")

            // Then
            assertTrue(controller.startedRequests.isEmpty())
            assertEquals(listOf(90.seconds), controller.seekPositions)
            assertEquals<List<NavigationCommand>>(
                listOf(NavigationCommand.NavigateOrPopTo(playerRoute(episodeNumber = 1))),
                commands,
            )
        }

    @Test
    fun `GIVEN an episode missing from the series WHEN opening its link THEN shows the Episodes tab and says so`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(isPro = true)

            // When
            opener.open("https://www.bibleplanner.app/e/genesis/7")

            // Then
            assertEquals(listOf<MainNavRouteDestination>(MainNavRouteDestination.Episodes), tabs)
            assertIs<AppSnackbarMessage.Resource>(messages.single())
            assertEquals<List<NavigationCommand>>(listOf(NavigationCommand.NavigateOrPopTo(MainNavRoute)), commands)
            assertEquals("unavailable", resultOf(AnalyticsEventNames.EPISODE_LINK_OPENED))
        }

    @Test
    fun `GIVEN an episode with no take to play WHEN opening its link THEN shows the Episodes tab and says so`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(
                series = BookSeriesModel.Loaded(
                    seriesProgress(
                        bookId = BookId.GEN,
                        episodes = listOf(
                            episode(
                                number = 0,
                                languages = emptyMap(),
                            ),
                        ),
                    ),
                ),
            )

            // When
            opener.open("https://www.bibleplanner.app/e/genesis/0")

            // Then
            assertEquals(listOf<MainNavRouteDestination>(MainNavRouteDestination.Episodes), tabs)
            assertEquals(1, messages.size)
            assertEquals<List<NavigationCommand>>(listOf(NavigationCommand.NavigateOrPopTo(MainNavRoute)), commands)
            assertEquals("unavailable", resultOf(AnalyticsEventNames.EPISODE_LINK_OPENED))
        }

    @Test
    fun `GIVEN a series not published WHEN opening its link THEN shows the Episodes tab and says so`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(series = BookSeriesModel.NotPublished)

            // When
            opener.open("https://www.bibleplanner.app/e/genesis/1")

            // Then
            assertEquals(listOf<MainNavRouteDestination>(MainNavRouteDestination.Episodes), tabs)
            assertEquals(1, messages.size)
        }

    @Test
    fun `GIVEN an unreadable episode address WHEN opening it THEN shows the Episodes tab and says so`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()

            // When
            val isOpened = opener.open("https://www.bibleplanner.app/e/tobit/1")

            // Then
            assertTrue(isOpened)
            assertEquals(listOf<MainNavRouteDestination>(MainNavRouteDestination.Episodes), tabs)
            assertEquals(1, messages.size)
            assertEquals<List<Pair<String, Map<String, Any>>>>(
                listOf(AnalyticsEventNames.EPISODE_LINK_OPENED to mapOf("result" to "unavailable")),
                trackedEvents,
            )
        }

    @Test
    fun `GIVEN a series that failed to load WHEN opening its link THEN shows the Episodes tab and says so`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(series = BookSeriesModel.Failed(EpisodeFailureModel.UNAVAILABLE))

            // When
            opener.open("https://www.bibleplanner.app/e/genesis/1")

            // Then
            assertEquals(listOf<MainNavRouteDestination>(MainNavRouteDestination.Episodes), tabs)
            assertEquals(1, messages.size)
            assertEquals("failed", resultOf(AnalyticsEventNames.EPISODE_LINK_OPENED))
        }

    @Test
    fun `GIVEN App Check rejected the series WHEN opening its link THEN says the app could not be verified`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(series = BookSeriesModel.Failed(EpisodeFailureModel.APP_CHECK_REJECTED))

            // When
            opener.open("https://www.bibleplanner.app/e/genesis/1")

            // Then
            val message = assertIs<AppSnackbarMessage.Resource>(messages.single())
            assertEquals("episode_link_app_check_failed", message.key)
            assertEquals("failed", resultOf(AnalyticsEventNames.EPISODE_LINK_OPENED))
        }

    @Test
    fun `GIVEN a player of the book already open WHEN opening a link THEN shows that player again`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(
                isPro = true,
                openRoutes = listOf(playerRoute(episodeNumber = 0)),
            )

            // When
            opener.open("https://www.bibleplanner.app/e/genesis/1")

            // Then
            assertEquals<List<NavigationCommand>>(
                listOf(NavigationCommand.NavigateOrPopTo(playerRoute(episodeNumber = 0))),
                commands,
            )
        }

    @Test
    fun `GIVEN a saved session that never loads WHEN opening a Pro link THEN opens the paywall after waiting`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(
                isProFlow = emptyFlow(),
                awaitSessionRestored = { awaitCancellation() },
            )

            // When
            opener.open("https://www.bibleplanner.app/e/genesis/1")
            // Why: the opener runs in the app's scope, here the test's background, which advanceUntilIdle leaves alone.
            advanceTimeBy(accessWaitPast)
            runCurrent()

            // Then
            assertEquals("locked", resultOf(AnalyticsEventNames.EPISODE_LINK_OPENED))
            assertEquals<List<NavigationCommand>>(
                listOf(NavigationCommand.Navigate(PaywallNavRoute(PaywallEntrySource.EPISODES))),
                commands,
            )
        }

    @Test
    fun `GIVEN a paywall opened by a link WHEN the person turns Pro THEN closes it and plays the episode`() =
        runTest(testDispatcher) {
            // Given
            val isProFlow = MutableStateFlow(false)
            prepareScenario(isProFlow = isProFlow)
            opener.open("https://www.bibleplanner.app/e/genesis/1")

            // When
            isProFlow.value = true

            // Then
            val paywall = PaywallNavRoute(PaywallEntrySource.EPISODES)
            assertEquals<List<NavigationCommand>>(
                listOf(
                    NavigationCommand.Navigate(paywall),
                    NavigationCommand.NavigateBackFrom(paywall),
                    NavigationCommand.NavigateOrPopTo(playerRoute(episodeNumber = 1)),
                ),
                commands,
            )
            assertEquals(
                listOf("locked", "played"),
                trackedEvents
                    .filter { (name, _) -> name == AnalyticsEventNames.EPISODE_LINK_OPENED }
                    .map { (_, params) -> params["result"] },
            )
        }

    @Test
    fun `GIVEN a link still waiting WHEN opening a newer link THEN only the newer one opens`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(
                isPro = true,
                awaitSessionRestored = { awaitCancellation() },
            )
            opener.open("https://www.bibleplanner.app/e/genesis/1")

            // When
            opener.open("https://www.bibleplanner.app/e/genesis/0")
            // Why: the opener runs in the app's scope, here the test's background, which advanceUntilIdle leaves alone.
            advanceTimeBy(accessWaitPast)
            runCurrent()

            // Then
            assertEquals<List<NavigationCommand>>(
                listOf(NavigationCommand.NavigateOrPopTo(playerRoute(episodeNumber = 0))),
                commands,
            )
            assertEquals(listOf("played"), trackedEvents.map { (_, params) -> params["result"] })
        }

    private fun resultOf(name: String): Any? =
        trackedEvents.single { (eventName, _) -> eventName == name }.second["result"]

    private fun playerRoute(episodeNumber: Int): EpisodePlayerNavRoute = EpisodePlayerNavRoute(
        bookId = BookId.GEN.name,
        episodeNumber = episodeNumber,
    )

    private fun TestScope.prepareScenario(
        series: BookSeriesModel = genesis,
        isPro: Boolean = false,
        isProFlow: Flow<Boolean>? = null,
        session: EpisodePlaybackSessionModel? = null,
        awaitSessionRestored: AwaitSessionRestored = AwaitSessionRestored {},
        openRoutes: List<NavKey> = emptyList(),
    ) {
        controller = FakeEpisodePlaybackController()
        controller.setSession(session)
        commands = mutableListOf()
        tabs = mutableListOf()
        messages = mutableListOf()
        trackedEvents = mutableListOf()
        val navigator = Navigator()
        val mainTabRequests = MainTabRequests()
        val appSnackbarController = AppSnackbarController()
        val trackEvent = TrackEvent { name, params -> trackedEvents += name to params }
        backgroundScope.launch { navigator.commands.collect { command -> commands += command } }
        backgroundScope.launch {
            mainTabRequests.pending.filterNotNull().collect { tab ->
                tabs += tab
                mainTabRequests.markApplied(tab)
            }
        }
        backgroundScope.launch { appSnackbarController.messages.collect { message -> messages += message } }
        opener = EpisodeShareLinkOpener(
            parser = EpisodeShareLinkParser(findEpisodeBookId = { slug -> BookId.GEN.takeIf { slug == "genesis" } }),
            applicationScope = ApplicationScope(backgroundScope),
            observeBookSeries = { MutableStateFlow(series) },
            observeIsProUser = { isProFlow ?: MutableStateFlow(isPro) },
            awaitSessionRestored = awaitSessionRestored,
            localeObserver = EpisodeLocaleObserver(
                getAppLanguageFlow = { MutableStateFlow(Language.ENGLISH) },
                loadEpisodeBookNames = { mapOf(BookId.GEN to "Genesis") },
            ),
            accessGate = EpisodeAccessGate(
                getAuthenticatedUserId = { "user-1" },
                navigator = navigator,
                trackEvent = trackEvent,
            ),
            playbackStarter = EpisodePlaybackStarter(
                playbackController = controller,
                languagePicker = EpisodeLanguagePicker(),
                isPlayerScreenAvailable = { true },
                trackEvent = trackEvent,
            ),
            navigator = navigator,
            appBackStack = AppBackStack().apply {
                openRoutes.forEach { route -> execute(NavigationCommand.Navigate(route)) }
            },
            mainTabRequests = mainTabRequests,
            appSnackbarController = appSnackbarController,
            trackEvent = trackEvent,
        )
    }
}
