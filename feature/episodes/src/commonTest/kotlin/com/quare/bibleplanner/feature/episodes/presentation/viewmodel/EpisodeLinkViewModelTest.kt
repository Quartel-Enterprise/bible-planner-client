package com.quare.bibleplanner.feature.episodes.presentation.viewmodel

import com.quare.bibleplanner.core.chapterlistening.domain.episode.EpisodePlaybackStarter
import com.quare.bibleplanner.core.chapterlistening.domain.model.EpisodePlaybackSessionModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.EpisodePlaybackStatusModel
import com.quare.bibleplanner.core.chapterlistening.testing.FakeEpisodePlaybackController
import com.quare.bibleplanner.core.chapterlistening.testing.session
import com.quare.bibleplanner.core.connection.domain.model.ConnectionFailureCause
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeFailureModel
import com.quare.bibleplanner.core.episodes.domain.resolver.EpisodeLanguagePicker
import com.quare.bibleplanner.core.episodes.testing.ENGLISH_DURATION_SECONDS
import com.quare.bibleplanner.core.episodes.testing.episode
import com.quare.bibleplanner.core.episodes.testing.seriesProgress
import com.quare.bibleplanner.core.model.NavigationCommand
import com.quare.bibleplanner.core.model.Navigator
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.model.route.EpisodePlayerNavRoute
import com.quare.bibleplanner.core.model.route.PaywallEntrySource
import com.quare.bibleplanner.core.model.route.PaywallNavRoute
import com.quare.bibleplanner.core.presentation.testing.ViewModelTestStore
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsEventNames
import com.quare.bibleplanner.core.provider.analytics.domain.usecase.TrackEvent
import com.quare.bibleplanner.core.utils.locale.Language
import com.quare.bibleplanner.feature.episodes.domain.model.BookSeriesModel
import com.quare.bibleplanner.feature.episodes.presentation.helper.EpisodeAccessGate
import com.quare.bibleplanner.feature.episodes.presentation.helper.EpisodeLocaleObserver
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeLinkModel
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeLinkUiEvent
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeLinkUiState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.seconds

@OptIn(ExperimentalCoroutinesApi::class)
internal class EpisodeLinkViewModelTest {
    private val testDispatcher = UnconfinedTestDispatcher()
    private val viewModelStore = ViewModelTestStore(testDispatcher)
    private val genesis = BookSeriesModel.Loaded(
        seriesProgress(
            bookId = BookId.GEN,
            episodes = listOf(episode(0), episode(1), episode(2)),
        ),
    )
    private val genesisWithoutIntro = BookSeriesModel.Loaded(
        seriesProgress(
            bookId = BookId.GEN,
            episodes = listOf(episode(1), episode(2)),
        ),
    )
    private val bookIdsBySlug = mapOf(
        "genesis" to BookId.GEN,
        "1-samuel" to BookId.FIRST_SA,
    )
    private lateinit var viewModel: EpisodeLinkViewModel
    private lateinit var bookSeries: MutableStateFlow<BookSeriesModel>
    private lateinit var isProUser: MutableStateFlow<Boolean>
    private lateinit var controller: FakeEpisodePlaybackController
    private lateinit var commands: MutableList<NavigationCommand>
    private lateinit var trackedEvents: MutableList<Pair<String, Map<String, Any>>>
    private lateinit var observedBookIds: MutableList<BookId>

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `GIVEN a slug that is no book WHEN opening the link THEN it is unavailable and observes nothing`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(link = link(bookSlug = "tobit"))

            // When
            val state = viewModel.uiState.value

            // Then
            assertEquals(EpisodeLinkUiState.Unavailable, state)
            assertTrue(observedBookIds.isEmpty())
            assertTrue(commands.isEmpty())
        }

    @Test
    fun `GIVEN a negative episode number WHEN opening the link THEN it is unavailable and observes nothing`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(link = link(episodeNumber = -1))

            // When
            val state = viewModel.uiState.value

            // Then
            assertEquals(EpisodeLinkUiState.Unavailable, state)
            assertTrue(observedBookIds.isEmpty())
        }

    @Test
    fun `GIVEN a pipeline slug of two words WHEN opening the link THEN observes that book series`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(
                link = link(bookSlug = "1-samuel"),
                series = BookSeriesModel.Loading,
            )

            // When
            val observed = observedBookIds

            // Then
            assertEquals(listOf(BookId.FIRST_SA), observed)
        }

    @Test
    fun `GIVEN the series loading WHEN opening the link THEN it is loading and navigates nowhere`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(series = BookSeriesModel.Loading)

            // When
            val state = viewModel.uiState.value

            // Then
            assertEquals(EpisodeLinkUiState.Loading, state)
            assertTrue(commands.isEmpty())
        }

    @Test
    fun `GIVEN the subscription not known yet WHEN the series loads THEN it is still loading`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(isProFlow = emptyFlow())

            // When
            val state = viewModel.uiState.value

            // Then
            assertEquals(EpisodeLinkUiState.Loading, state)
            assertTrue(commands.isEmpty())
        }

    @Test
    fun `GIVEN a series not published WHEN the link resolves THEN it is unavailable`() = viewModelStore.runTest {
        // Given
        prepareScenario(series = BookSeriesModel.NotPublished)

        // When
        val state = viewModel.uiState.value

        // Then
        assertEquals(EpisodeLinkUiState.Unavailable, state)
        assertTrue(commands.isEmpty())
    }

    @Test
    fun `GIVEN a series that failed to load WHEN the link resolves THEN it failed and navigates nowhere`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(series = BookSeriesModel.Failed(EpisodeFailureModel.UNAVAILABLE))

            // When
            val state = viewModel.uiState.value

            // Then
            assertEquals(
                EpisodeLinkUiState.Failed(
                    isAppCheckRejected = false,
                    cause = ConnectionFailureCause.SERVER,
                ),
                state,
            )
            assertTrue(commands.isEmpty())
        }

    @Test
    fun `GIVEN App Check rejected the series WHEN the link resolves THEN it failed for App Check`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(series = BookSeriesModel.Failed(EpisodeFailureModel.APP_CHECK_REJECTED))

            // When
            val state = viewModel.uiState.value

            // Then
            assertEquals(
                EpisodeLinkUiState.Failed(
                    isAppCheckRejected = true,
                    cause = null,
                ),
                state,
            )
        }

    @Test
    fun `GIVEN a series that failed to load WHEN retrying THEN asks for the series again and opens the episode`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(
                series = BookSeriesModel.Failed(EpisodeFailureModel.UNAVAILABLE),
                seriesOnRetry = genesis,
                isPro = true,
            )

            // When
            viewModel.onEvent(EpisodeLinkUiEvent.OnRetryClick)

            // Then
            assertEquals(listOf(BookId.GEN, BookId.GEN), observedBookIds)
            assertEquals(EpisodeLinkUiState.Opened, viewModel.uiState.value)
        }

    @Test
    fun `GIVEN the series loading WHEN retrying THEN does not ask for it again`() = viewModelStore.runTest {
        // Given
        prepareScenario(series = BookSeriesModel.Loading)

        // When
        viewModel.onEvent(EpisodeLinkUiEvent.OnRetryClick)

        // Then
        assertEquals(listOf(BookId.GEN), observedBookIds)
    }

    @Test
    fun `GIVEN an episode missing from the series WHEN the link resolves THEN it is unavailable`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(link = link(episodeNumber = 7))

            // When
            val state = viewModel.uiState.value

            // Then
            assertEquals(EpisodeLinkUiState.Unavailable, state)
            assertTrue(commands.isEmpty())
        }

    @Test
    fun `GIVEN a Pro user WHEN the link resolves THEN starts the episode at the link start and opens its player`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(
                link = link(
                    startSeconds = 492,
                    language = Language.PORTUGUESE_BRAZIL,
                ),
                isPro = true,
            )

            // When
            val state = viewModel.uiState.value

            // Then
            assertEquals(EpisodeLinkUiState.Opened, state)
            assertEquals<List<NavigationCommand>>(
                listOf(NavigationCommand.Navigate(playerRoute(episodeNumber = 1))),
                commands,
            )
            assertEquals(
                listOf(
                    Triple(
                        first = 1,
                        second = Language.PORTUGUESE_BRAZIL,
                        third = 492.seconds,
                    ),
                ),
                controller.startedRequests.map { request ->
                    Triple(
                        first = request.episode,
                        second = request.language,
                        third = request.startPosition,
                    )
                },
            )
        }

    @Test
    fun `GIVEN the episode already loaded WHEN the link opens it THEN only moves it to the link start`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(
                link = link(startSeconds = 492),
                isPro = true,
                session = session(
                    bookId = BookId.GEN,
                    episode = 1,
                    status = EpisodePlaybackStatusModel.PAUSED,
                ),
            )

            // When
            val starts = controller.startedRequests

            // Then
            assertTrue(starts.isEmpty())
            assertEquals(listOf(492.seconds), controller.seekPositions)
            assertEquals(EpisodeLinkUiState.Opened, viewModel.uiState.value)
        }

    @Test
    fun `GIVEN the episode already playing WHEN the link start is past the end of its take THEN does not move it`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(
                link = link(startSeconds = ENGLISH_DURATION_SECONDS + 300),
                isPro = true,
                session = session(
                    bookId = BookId.GEN,
                    episode = 1,
                    status = EpisodePlaybackStatusModel.PLAYING,
                ),
            )

            // When
            val seeks = controller.seekPositions

            // Then
            assertTrue(seeks.isEmpty())
            assertEquals(EpisodeLinkUiState.Opened, viewModel.uiState.value)
        }

    @Test
    fun `GIVEN the episode ended WHEN the link opens it THEN starts it again at the link start`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(
                link = link(startSeconds = 90),
                isPro = true,
                session = session(
                    bookId = BookId.GEN,
                    episode = 1,
                    status = EpisodePlaybackStatusModel.FINISHED,
                ),
            )

            // When
            val starts = controller.startedRequests

            // Then
            assertEquals(listOf(90.seconds), starts.map { request -> request.startPosition })
            assertTrue(controller.seekPositions.isEmpty())
        }

    @Test
    fun `GIVEN a link starting at zero WHEN it opens the player THEN starts where the person stopped`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(
                link = link(startSeconds = 0),
                isPro = true,
            )

            // When
            val starts = controller.startedRequests

            // Then
            assertEquals(listOf(null), starts.map { request -> request.startPosition })
        }

    @Test
    fun `GIVEN the subscription not known yet WHEN a link to the free introduction resolves THEN opens it`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(
                link = link(episodeNumber = 0),
                isProFlow = emptyFlow(),
            )

            // When
            val state = viewModel.uiState.value

            // Then
            assertEquals(EpisodeLinkUiState.Opened, state)
        }

    @Test
    fun `GIVEN the subscription not known yet WHEN the series fails THEN it failed rather than loading`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(
                series = BookSeriesModel.Failed(EpisodeFailureModel.UNAVAILABLE),
                isProFlow = emptyFlow(),
            )

            // When
            val state = viewModel.uiState.value

            // Then
            assertEquals(
                EpisodeLinkUiState.Failed(
                    isAppCheckRejected = false,
                    cause = ConnectionFailureCause.SERVER,
                ),
                state,
            )
        }

    @Test
    fun `GIVEN a free user WHEN a link to the free introduction resolves THEN opens its player`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(
                link = link(episodeNumber = 0),
                isPro = false,
            )

            // When
            val state = viewModel.uiState.value

            // Then
            assertEquals(EpisodeLinkUiState.Opened, state)
            assertEquals<List<NavigationCommand>>(
                listOf(NavigationCommand.Navigate(playerRoute(episodeNumber = 0))),
                commands,
            )
        }

    @Test
    fun `GIVEN the player opened WHEN the series emits again THEN does not open it again`() = viewModelStore.runTest {
        // Given
        prepareScenario(isPro = true)

        // When
        bookSeries.value = BookSeriesModel.Loaded(genesis.seriesProgress.copy(progress = emptyList()))
        bookSeries.value = BookSeriesModel.NotPublished

        // Then
        assertEquals(EpisodeLinkUiState.Opened, viewModel.uiState.value)
        assertEquals(1, commands.size)
    }

    @Test
    fun `GIVEN a free user WHEN a Pro episode resolves THEN it is locked with the free introduction to offer`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(isPro = false)

            // When
            val state = viewModel.uiState.value

            // Then
            assertEquals(
                EpisodeLinkUiState.Locked(
                    bookName = "Genesis",
                    episodeNumber = 1,
                    title = "Episode 1",
                    introEpisodeNumber = 0,
                ),
                state,
            )
            assertTrue(commands.isEmpty())
        }

    @Test
    fun `GIVEN a link in Portuguese WHEN a Pro episode is locked THEN titles it in Portuguese`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(
                link = link(language = Language.PORTUGUESE_BRAZIL),
                isPro = false,
            )

            // When
            val state = viewModel.uiState.value

            // Then
            assertEquals(
                EpisodeLinkUiState.Locked(
                    bookName = "Genesis",
                    episodeNumber = 1,
                    title = "Episodio 1",
                    introEpisodeNumber = 0,
                ),
                state,
            )
        }

    @Test
    fun `GIVEN a book without an introduction WHEN a Pro episode is locked THEN offers no introduction`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(
                series = genesisWithoutIntro,
                isPro = false,
            )

            // When
            val state = viewModel.uiState.value

            // Then
            assertEquals(
                EpisodeLinkUiState.Locked(
                    bookName = "Genesis",
                    episodeNumber = 1,
                    title = "Episode 1",
                    introEpisodeNumber = null,
                ),
                state,
            )
        }

    @Test
    fun `GIVEN a locked episode WHEN the person becomes Pro THEN opens its player`() = viewModelStore.runTest {
        // Given
        prepareScenario(isPro = false)

        // When
        isProUser.value = true

        // Then
        assertEquals(EpisodeLinkUiState.Opened, viewModel.uiState.value)
        assertEquals<List<NavigationCommand>>(
            listOf(NavigationCommand.Navigate(playerRoute(episodeNumber = 1))),
            commands,
        )
    }

    @Test
    fun `GIVEN a locked episode of a signed-in user WHEN tapping Pro THEN opens the paywall and tracks the lock`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(isPro = false)

            // When
            viewModel.onEvent(EpisodeLinkUiEvent.OnProClick)

            // Then
            assertEquals<List<NavigationCommand>>(
                listOf(NavigationCommand.Navigate(PaywallNavRoute(PaywallEntrySource.EPISODES))),
                commands,
            )
            assertEquals<List<Pair<String, Map<String, Any>>>>(
                listOf(
                    AnalyticsEventNames.EPISODE_LOCKED to mapOf(
                        "book_id" to "gen",
                        "episode_number" to 1,
                        "reason" to "not_pro",
                    ),
                ),
                trackedEvents,
            )
        }

    @Test
    fun `GIVEN a locked episode signed out WHEN tapping Pro THEN opens the paywall`() = viewModelStore.runTest {
        // Given
        prepareScenario(
            isPro = false,
            userId = null,
        )

        // When
        viewModel.onEvent(EpisodeLinkUiEvent.OnProClick)

        // Then
        assertEquals<List<NavigationCommand>>(
            listOf(
                NavigationCommand.Navigate(PaywallNavRoute(PaywallEntrySource.EPISODES)),
            ),
            commands,
        )
    }

    @Test
    fun `GIVEN a locked episode WHEN tapping the introduction THEN opens its player in the link language`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(
                link = link(
                    startSeconds = 300,
                    language = Language.PORTUGUESE_BRAZIL,
                ),
                isPro = false,
            )

            // When
            viewModel.onEvent(EpisodeLinkUiEvent.OnIntroClick)

            // Then
            assertEquals(EpisodeLinkUiState.Opened, viewModel.uiState.value)
            assertEquals<List<NavigationCommand>>(
                listOf(NavigationCommand.Navigate(playerRoute(episodeNumber = 0))),
                commands,
            )
            assertEquals(
                listOf(
                    Triple(
                        first = 0,
                        second = Language.PORTUGUESE_BRAZIL,
                        third = null,
                    ),
                ),
                controller.startedRequests.map { request ->
                    Triple(
                        first = request.episode,
                        second = request.language,
                        third = request.startPosition,
                    )
                },
            )
            assertEquals<List<Pair<String, Map<String, Any>>>>(
                listOf(
                    AnalyticsEventNames.EPISODE_CLICKED to mapOf(
                        "book_id" to "gen",
                        "episode_number" to 0,
                        "is_locked" to false,
                        "source" to "episode_link",
                    ),
                ),
                trackedEvents,
            )
        }

    @Test
    fun `GIVEN a book without an introduction WHEN tapping the introduction THEN nothing opens`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(
                series = genesisWithoutIntro,
                isPro = false,
            )

            // When
            viewModel.onEvent(EpisodeLinkUiEvent.OnIntroClick)

            // Then
            assertTrue(commands.isEmpty())
            assertTrue(controller.startedRequests.isEmpty())
        }

    private fun playerRoute(episodeNumber: Int): EpisodePlayerNavRoute = EpisodePlayerNavRoute(
        bookId = BookId.GEN.name,
        episodeNumber = episodeNumber,
    )

    private fun link(
        bookSlug: String = "genesis",
        episodeNumber: Int = 1,
        startSeconds: Int? = null,
        language: Language? = null,
    ): EpisodeLinkModel = EpisodeLinkModel(
        bookSlug = bookSlug,
        episodeNumber = episodeNumber,
        startSeconds = startSeconds,
        language = language,
    )

    private fun TestScope.prepareScenario(
        link: EpisodeLinkModel = link(),
        series: BookSeriesModel = genesis,
        seriesOnRetry: BookSeriesModel = series,
        isPro: Boolean = false,
        isProFlow: Flow<Boolean>? = null,
        userId: String? = "user-1",
        session: EpisodePlaybackSessionModel? = null,
    ) {
        bookSeries = MutableStateFlow(series)
        controller = FakeEpisodePlaybackController()
        controller.setSession(session)
        isProUser = MutableStateFlow(isPro)
        commands = mutableListOf()
        trackedEvents = mutableListOf()
        observedBookIds = mutableListOf()
        val navigator = Navigator()
        val trackEvent = TrackEvent { name, params -> trackedEvents += name to params }
        backgroundScope.launch { navigator.commands.collect { command -> commands += command } }
        viewModel = viewModelStore.create(EpisodeLinkViewModel::class) {
            EpisodeLinkViewModel(
                link = link,
                accessGate = EpisodeAccessGate(
                    getAuthenticatedUserId = { userId },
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
                trackEvent = trackEvent,
                findEpisodeBookId = { slug -> bookIdsBySlug[slug] },
                observeBookSeries = { bookId ->
                    observedBookIds += bookId
                    if (observedBookIds.size == 1) bookSeries else MutableStateFlow(seriesOnRetry)
                },
                localeObserver = EpisodeLocaleObserver(
                    getAppLanguageFlow = { MutableStateFlow(Language.ENGLISH) },
                    loadEpisodeBookNames = { mapOf(BookId.GEN to "Genesis") },
                ),
                observeIsProUser = { isProFlow ?: isProUser },
            )
        }
    }
}
