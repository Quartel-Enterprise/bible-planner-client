package com.quare.bibleplanner.feature.episodes.presentation.viewmodel

import com.quare.bibleplanner.core.chapterlistening.domain.episode.EpisodeListenedActions
import com.quare.bibleplanner.core.chapterlistening.domain.episode.EpisodePlaybackStarter
import com.quare.bibleplanner.core.chapterlistening.domain.model.EpisodePlaybackStatusModel
import com.quare.bibleplanner.core.chapterlistening.testing.FakeEpisodePlaybackController
import com.quare.bibleplanner.core.chapterlistening.testing.session
import com.quare.bibleplanner.core.connection.domain.model.ConnectionFailureCause
import com.quare.bibleplanner.core.episodes.domain.model.ContinueEpisodeKind
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeDownloadEventModel
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeDownloadKeyModel
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeDownloadModel
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeDownloadsModel
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeFailureModel
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeProgressModel
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeSeriesProgressModel
import com.quare.bibleplanner.core.episodes.domain.resolver.ContinueEpisodeSelector
import com.quare.bibleplanner.core.episodes.domain.resolver.EpisodeLanguagePicker
import com.quare.bibleplanner.core.episodes.domain.resolver.SeriesProgressSummarizer
import com.quare.bibleplanner.core.episodes.testing.episode
import com.quare.bibleplanner.core.episodes.testing.illustratedEpisode
import com.quare.bibleplanner.core.episodes.testing.languageDetails
import com.quare.bibleplanner.core.episodes.testing.part
import com.quare.bibleplanner.core.episodes.testing.progress
import com.quare.bibleplanner.core.episodes.testing.seriesProgress
import com.quare.bibleplanner.core.episodes.testing.thumbnailUrl
import com.quare.bibleplanner.core.model.NavigationCommand
import com.quare.bibleplanner.core.model.Navigator
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.model.route.EpisodePlayerNavRoute
import com.quare.bibleplanner.core.model.route.EpisodeSeriesNavRoute
import com.quare.bibleplanner.core.model.route.PaywallEntrySource
import com.quare.bibleplanner.core.model.route.PaywallNavRoute
import com.quare.bibleplanner.core.presentation.testing.ViewModelTestStore
import com.quare.bibleplanner.core.provider.analytics.domain.model.EventAnalytics
import com.quare.bibleplanner.core.provider.analytics.domain.usecase.TrackEvent
import com.quare.bibleplanner.core.utils.locale.Language
import com.quare.bibleplanner.feature.episodes.domain.model.BookSeriesModel
import com.quare.bibleplanner.feature.episodes.presentation.helper.EpisodeAccessGate
import com.quare.bibleplanner.feature.episodes.presentation.helper.EpisodeDownloadActions
import com.quare.bibleplanner.feature.episodes.presentation.helper.EpisodeLocaleObserver
import com.quare.bibleplanner.feature.episodes.presentation.helper.EpisodePartGrouper
import com.quare.bibleplanner.feature.episodes.presentation.helper.EpisodePlaybackFailureWatcher
import com.quare.bibleplanner.feature.episodes.presentation.helper.EpisodePlaybackRequester
import com.quare.bibleplanner.feature.episodes.presentation.helper.SeriesCompletionCelebrator
import com.quare.bibleplanner.feature.episodes.presentation.helper.ShownEpisodePlayers
import com.quare.bibleplanner.feature.episodes.presentation.helper.ShownSeriesCelebrations
import com.quare.bibleplanner.feature.episodes.presentation.mapper.EpisodeRowMapper
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeDownloadItemUiModel
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeDownloadsUiModel
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodePartTitleModel
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodePartUiModel
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeRowDownload
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeRowPlayback
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeRowUiModel
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeSeriesUiAction
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeSeriesUiEvent
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeSeriesUiState
import com.quare.bibleplanner.feature.episodes.presentation.model.SeriesContinueUiModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

@OptIn(ExperimentalCoroutinesApi::class)
internal class EpisodeSeriesViewModelTest {
    private val testDispatcher = UnconfinedTestDispatcher()
    private val viewModelStore = ViewModelTestStore(testDispatcher)
    private val areCoverAnimationsEnabled = MutableStateFlow(false)
    private val route = EpisodeSeriesNavRoute(BookId.GEN.name)
    private val genesis = seriesProgress(
        bookId = BookId.GEN,
        episodes = listOf(
            episode(
                number = 0,
                chapters = null,
            ),
            episode(
                number = 1,
                chapters = 1..2,
            ),
            episode(
                number = 2,
                chapters = 3..3,
            ),
        ),
        progress = listOf(
            progress(
                episode = 0,
                isFinished = true,
                updatedAtEpochMillis = 5,
            ),
            progress(
                episode = 1,
                positionSeconds = 150.0,
                updatedAtEpochMillis = 10,
            ),
        ),
        parts = listOf(
            part(
                title = "A criacao",
                firstEpisode = 1,
                lastEpisode = 2,
            ),
        ),
    )
    private val loadedGenesis = BookSeriesModel.Loaded(genesis)
    private val illustratedGenesis = BookSeriesModel.Loaded(
        seriesProgress(
            bookId = BookId.GEN,
            episodes = listOf(illustratedEpisode(0), illustratedEpisode(1)),
        ),
    )
    private val completedGenesis = genesis.copy(
        progress = (0..2).map { number ->
            progress(
                episode = number,
                isFinished = true,
            )
        },
    )
    private lateinit var viewModel: EpisodeSeriesViewModel
    private lateinit var bookSeries: MutableStateFlow<BookSeriesModel>
    private lateinit var isProUser: MutableStateFlow<Boolean>
    private lateinit var controller: FakeEpisodePlaybackController
    private lateinit var commands: MutableList<NavigationCommand>
    private lateinit var actions: MutableList<EpisodeSeriesUiAction>
    private lateinit var trackedEvents: MutableList<Pair<String, Map<String, Any>>>
    private lateinit var observedBookIds: MutableList<BookId>
    private lateinit var downloads: MutableStateFlow<EpisodeDownloadsModel>
    private lateinit var downloadEvents: MutableSharedFlow<EpisodeDownloadEventModel>
    private lateinit var celebratedCount: MutableStateFlow<Int?>
    private lateinit var shownEpisodePlayers: ShownEpisodePlayers
    private lateinit var startedDownloads: MutableList<EpisodeDownloadKeyModel>
    private lateinit var cancelledDownloads: MutableList<EpisodeDownloadKeyModel>
    private lateinit var deletedDownloads: MutableList<EpisodeDownloadKeyModel>
    private lateinit var listenedMarks: MutableList<Triple<BookId, Int, Language>>
    private lateinit var notListenedMarks: MutableList<Pair<BookId, Int>>
    private lateinit var appLanguageFlow: MutableStateFlow<Language>
    private var deletedAllCount = 0

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `GIVEN the series loading WHEN opening it THEN shows Loading`() = viewModelStore.runTest {
        // Given
        val series = BookSeriesModel.Loading
        prepareScenario(series = series)

        // When
        val state = viewModel.uiState.value

        // Then
        assertEquals(EpisodeSeriesUiState.Loading, state)
        assertEquals(listOf(BookId.GEN), observedBookIds)
    }

    @Test
    fun `GIVEN the series not published WHEN opening it THEN shows NotPublished`() = viewModelStore.runTest {
        // Given
        val series = BookSeriesModel.NotPublished
        prepareScenario(series = series)

        // When
        val state = viewModel.uiState.value

        // Then
        assertEquals(EpisodeSeriesUiState.NotPublished, state)
    }

    @Test
    fun `GIVEN the series failing WHEN opening it THEN shows Failed`() = viewModelStore.runTest {
        // Given
        val series = BookSeriesModel.Failed(EpisodeFailureModel.UNAVAILABLE)
        prepareScenario(series = series)

        // When
        val state = viewModel.uiState.value

        // Then
        assertEquals(
            EpisodeSeriesUiState.Failed(
                isAppCheckRejected = false,
                cause = ConnectionFailureCause.SERVER,
            ),
            state,
        )
    }

    @Test
    fun `GIVEN App Check rejected the series WHEN opening it THEN shows the App Check failure`() =
        viewModelStore.runTest {
            // Given
            val series = BookSeriesModel.Failed(EpisodeFailureModel.APP_CHECK_REJECTED)
            prepareScenario(series = series)

            // When
            val state = viewModel.uiState.value

            // Then
            assertEquals(
                EpisodeSeriesUiState.Failed(
                    isAppCheckRejected = true,
                    cause = null,
                ),
                state,
            )
        }

    @Test
    fun `GIVEN a loaded series WHEN opening it THEN shows the summary the continue action and the parts`() =
        viewModelStore.runTest {
            // Given
            val series = loadedGenesis
            prepareScenario(series = series)

            // When
            val state = viewModel.uiState.value

            // Then
            assertEquals(
                EpisodeSeriesUiState.Loaded(
                    bookId = BookId.GEN,
                    bookName = "Genesis",
                    coverUrl = null,
                    areCoverAnimationsEnabled = false,
                    listenedCount = 1,
                    episodeCount = 3,
                    percent = 33,
                    isCompleted = false,
                    pendingCelebrationEpisodeCount = null,
                    continueAction = SeriesContinueUiModel(
                        episodeNumber = 1,
                        kind = ContinueEpisodeKind.CONTINUE,
                    ),
                    parts = listOf(
                        EpisodePartUiModel(
                            title = EpisodePartTitleModel.Introduction,
                            rows = listOf(
                                EpisodeRowUiModel(
                                    number = 0,
                                    title = "Episode 0",
                                    thumbnailUrl = null,
                                    firstChapter = null,
                                    lastChapter = null,
                                    durationMinutes = 10,
                                    progressPercent = 100,
                                    isFinished = true,
                                    isLocked = false,
                                    playback = EpisodeRowPlayback.NONE,
                                    download = EpisodeRowDownload.NotDownloaded,
                                ),
                            ),
                        ),
                        EpisodePartUiModel(
                            title = EpisodePartTitleModel.Range(
                                firstEpisode = 1,
                                lastEpisode = 2,
                            ),
                            rows = listOf(
                                EpisodeRowUiModel(
                                    number = 1,
                                    title = "Episode 1",
                                    thumbnailUrl = null,
                                    firstChapter = 1,
                                    lastChapter = 2,
                                    durationMinutes = 10,
                                    progressPercent = 25,
                                    isFinished = false,
                                    isLocked = true,
                                    playback = EpisodeRowPlayback.NONE,
                                    download = EpisodeRowDownload.NotDownloaded,
                                ),
                                EpisodeRowUiModel(
                                    number = 2,
                                    title = "Episode 2",
                                    thumbnailUrl = null,
                                    firstChapter = 3,
                                    lastChapter = 3,
                                    durationMinutes = 10,
                                    progressPercent = 0,
                                    isFinished = false,
                                    isLocked = true,
                                    playback = EpisodeRowPlayback.NONE,
                                    download = EpisodeRowDownload.NotDownloaded,
                                ),
                            ),
                        ),
                    ),
                    downloads = EpisodeDownloadsUiModel(
                        items = emptyList(),
                        totalBytes = 0,
                    ),
                ),
                state,
            )
        }

    @Test
    fun `GIVEN a loaded series WHEN one of its episodes starts playing THEN shows the row playing`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(series = loadedGenesis)

            // When
            controller.setSession(
                session(
                    bookId = BookId.GEN,
                    episode = 2,
                    status = EpisodePlaybackStatusModel.PLAYING,
                ),
            )

            // Then
            assertEquals(EpisodeRowPlayback.PLAYING, findRow(2).playback)
        }

    @Test
    fun `GIVEN a loaded series WHEN the user becomes Pro THEN unlocks every row`() = viewModelStore.runTest {
        // Given
        prepareScenario(series = loadedGenesis)

        // When
        isProUser.value = true

        // Then
        assertTrue(getLoadedState().parts.flatMap(EpisodePartUiModel::rows).none(EpisodeRowUiModel::isLocked))
    }

    @Test
    fun `GIVEN the free introduction WHEN clicking it THEN tracks the click and plays it`() = viewModelStore.runTest {
        // Given
        prepareScenario(series = loadedGenesis)

        // When
        viewModel.onEvent(EpisodeSeriesUiEvent.OnEpisodeClick(0))

        // Then
        assertEquals(0, controller.startedRequests.single().episode)
        assertEquals(
            listOf(
                "episode_clicked" to mapOf<String, Any>(
                    "book_id" to "gen",
                    "episode_number" to 0,
                    "is_locked" to false,
                    "source" to "episode_series",
                ),
            ),
            trackedEvents,
        )
    }

    @Test
    fun `GIVEN an episode heard partway in Portuguese WHEN clicking it in English THEN goes on in Portuguese`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(
                series = BookSeriesModel.Loaded(
                    seriesProgress(
                        bookId = BookId.GEN,
                        episodes = listOf(episode(0)),
                        progress = listOf(
                            progress(
                                episode = 0,
                                language = Language.PORTUGUESE_BRAZIL,
                                positionSeconds = 700.0,
                            ),
                        ),
                    ),
                ),
            )

            // When
            viewModel.onEvent(EpisodeSeriesUiEvent.OnEpisodeClick(0))

            // Then
            assertEquals(Language.PORTUGUESE_BRAZIL, controller.startedRequests.single().language)
        }

    @Test
    fun `GIVEN only the app language downloaded WHEN clicking an episode heard in another THEN plays the download`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(
                series = BookSeriesModel.Loaded(
                    seriesProgress(
                        bookId = BookId.GEN,
                        episodes = listOf(episode(0)),
                        progress = listOf(
                            progress(
                                episode = 0,
                                language = Language.PORTUGUESE_BRAZIL,
                                positionSeconds = 700.0,
                            ),
                        ),
                    ),
                ),
                downloadsModel = createDownloads(downloads = listOf(createDownload(genesisKey(0)))),
            )

            // When
            viewModel.onEvent(EpisodeSeriesUiEvent.OnEpisodeClick(0))

            // Then
            assertEquals(Language.ENGLISH, controller.startedRequests.single().language)
        }

    @Test
    fun `GIVEN a locked episode WHEN clicking it THEN tracks the lock and opens the paywall without playing`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(series = loadedGenesis)

            // When
            viewModel.onEvent(EpisodeSeriesUiEvent.OnEpisodeClick(2))

            // Then
            assertTrue(controller.startedRequests.isEmpty())
            assertEquals(
                listOf<NavigationCommand>(NavigationCommand.Navigate(PaywallNavRoute(PaywallEntrySource.EPISODES))),
                commands,
            )
            assertEquals(
                listOf(
                    "episode_clicked" to mapOf<String, Any>(
                        "book_id" to "gen",
                        "episode_number" to 2,
                        "is_locked" to true,
                        "source" to "episode_series",
                    ),
                    "episode_locked" to mapOf<String, Any>(
                        "book_id" to "gen",
                        "episode_number" to 2,
                        "reason" to "not_pro",
                    ),
                ),
                trackedEvents,
            )
        }

    @Test
    fun `GIVEN the episode playing WHEN clicking it THEN keeps it playing and opens its player`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(
                series = loadedGenesis,
                isPlayerScreenAvailable = true,
            )
            controller.setSession(
                session(
                    bookId = BookId.GEN,
                    episode = 0,
                    status = EpisodePlaybackStatusModel.PLAYING,
                ),
            )

            // When
            viewModel.onEvent(EpisodeSeriesUiEvent.OnEpisodeClick(0))

            // Then
            assertEquals(0, controller.toggleCount)
            assertTrue(controller.startedRequests.isEmpty())
            assertEquals(listOf("episode_clicked"), trackedEvents.map { (name, _) -> name })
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
    fun `GIVEN a loaded series WHEN clicking an episode it does not have THEN does nothing`() = viewModelStore.runTest {
        // Given
        prepareScenario(series = loadedGenesis)

        // When
        viewModel.onEvent(EpisodeSeriesUiEvent.OnEpisodeClick(42))

        // Then
        assertTrue(trackedEvents.isEmpty())
        assertTrue(controller.startedRequests.isEmpty())
    }

    @Test
    fun `GIVEN the series loading WHEN clicking an episode or continue THEN does nothing`() = viewModelStore.runTest {
        // Given
        prepareScenario(series = BookSeriesModel.Loading)

        // When
        viewModel.onEvent(EpisodeSeriesUiEvent.OnEpisodeClick(0))
        viewModel.onEvent(EpisodeSeriesUiEvent.OnContinueClick)

        // Then
        assertTrue(trackedEvents.isEmpty())
        assertTrue(controller.startedRequests.isEmpty())
    }

    @Test
    fun `GIVEN a Pro user WHEN clicking continue THEN tracks it from the series and plays the episode`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(
                series = loadedGenesis,
                isPro = true,
            )

            // When
            viewModel.onEvent(EpisodeSeriesUiEvent.OnContinueClick)

            // Then
            assertEquals(1, controller.startedRequests.single().episode)
            assertEquals(
                listOf(
                    "episode_series_continue_clicked" to mapOf<String, Any>(
                        "book_id" to "gen",
                        "episode_number" to 1,
                        "source" to "episode_series",
                    ),
                ),
                trackedEvents,
            )
        }

    @Test
    fun `GIVEN the series WHEN clicking back THEN tracks it and navigates back`() = viewModelStore.runTest {
        // Given
        prepareScenario(series = loadedGenesis)

        // When
        viewModel.onEvent(EpisodeSeriesUiEvent.OnBackClick)

        // Then
        assertEquals(listOf<NavigationCommand>(NavigationCommand.NavigateBack), commands)
        assertEquals(
            listOf(
                "episode_series_back_clicked" to mapOf<String, Any>(
                    "book_id" to "gen",
                    "is_beside_list" to false,
                ),
            ),
            trackedEvents,
        )
    }

    @Test
    fun `GIVEN the series beside the list WHEN clicking close THEN tracks it and closes this route`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(series = loadedGenesis)

            // When
            viewModel.onEvent(EpisodeSeriesUiEvent.OnCloseClick)

            // Then
            assertEquals(listOf<NavigationCommand>(NavigationCommand.NavigateBackFrom(route)), commands)
            assertEquals(
                listOf(
                    "episode_series_back_clicked" to mapOf<String, Any>(
                        "book_id" to "gen",
                        "is_beside_list" to true,
                    ),
                ),
                trackedEvents,
            )
        }

    @Test
    fun `GIVEN the series failed WHEN clicking retry THEN fetches the series again`() = viewModelStore.runTest {
        // Given
        prepareScenario(series = BookSeriesModel.Failed(EpisodeFailureModel.UNAVAILABLE))

        // When
        viewModel.onEvent(EpisodeSeriesUiEvent.OnRetryClick)

        // Then
        assertEquals(listOf(BookId.GEN, BookId.GEN), observedBookIds)
        assertEquals(
            listOf("episodes_retry_clicked" to mapOf<String, Any>("screen" to "episode_series")),
            trackedEvents,
        )
    }

    @Test
    fun `GIVEN an episode started here WHEN it fails with no connection THEN shows the playback failure once`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(series = loadedGenesis)
            viewModel.onEvent(EpisodeSeriesUiEvent.OnEpisodeClick(0))

            // When
            controller.setSession(
                session(
                    bookId = BookId.GEN,
                    episode = 0,
                    status = EpisodePlaybackStatusModel.UNAVAILABLE,
                    failure = EpisodeFailureModel.NO_CONNECTION,
                ),
            )
            controller.setSession(
                session(
                    bookId = BookId.GEN,
                    episode = 0,
                    status = EpisodePlaybackStatusModel.UNAVAILABLE,
                    failure = EpisodeFailureModel.NO_CONNECTION,
                    position = 1.seconds,
                ),
            )

            // Then
            assertEquals(listOf<EpisodeSeriesUiAction>(EpisodeSeriesUiAction.ShowPlaybackFailure), actions)
        }

    @Test
    fun `GIVEN an episode started here WHEN it turns out unavailable THEN shows the playback failure`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(series = loadedGenesis)
            viewModel.onEvent(EpisodeSeriesUiEvent.OnEpisodeClick(0))

            // When
            controller.setSession(
                session(
                    bookId = BookId.GEN,
                    episode = 0,
                    status = EpisodePlaybackStatusModel.UNAVAILABLE,
                    failure = EpisodeFailureModel.UNAVAILABLE,
                ),
            )

            // Then
            assertEquals(listOf<EpisodeSeriesUiAction>(EpisodeSeriesUiAction.ShowPlaybackFailure), actions)
        }

    @Test
    fun `GIVEN an episode continued here WHEN it fails with no connection THEN shows the playback failure`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(
                series = loadedGenesis,
                isPro = true,
            )
            viewModel.onEvent(EpisodeSeriesUiEvent.OnContinueClick)

            // When
            controller.setSession(
                session(
                    bookId = BookId.GEN,
                    episode = 1,
                    status = EpisodePlaybackStatusModel.UNAVAILABLE,
                    failure = EpisodeFailureModel.NO_CONNECTION,
                ),
            )

            // Then
            assertEquals(listOf<EpisodeSeriesUiAction>(EpisodeSeriesUiAction.ShowPlaybackFailure), actions)
        }

    @Test
    fun `GIVEN an episode started here WHEN it fails for another reason THEN shows no playback failure`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(series = loadedGenesis)
            viewModel.onEvent(EpisodeSeriesUiEvent.OnEpisodeClick(0))

            // When
            controller.setSession(
                session(
                    bookId = BookId.GEN,
                    episode = 0,
                    status = EpisodePlaybackStatusModel.UNAVAILABLE,
                    failure = EpisodeFailureModel.LOGIN_REQUIRED,
                ),
            )

            // Then
            assertTrue(actions.isEmpty())
        }

    @Test
    fun `GIVEN an episode started elsewhere WHEN it fails with no connection THEN shows no playback failure`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(series = loadedGenesis)

            // When
            controller.setSession(
                session(
                    bookId = BookId.GEN,
                    episode = 0,
                    status = EpisodePlaybackStatusModel.UNAVAILABLE,
                    failure = EpisodeFailureModel.NO_CONNECTION,
                ),
            )

            // Then
            assertTrue(actions.isEmpty())
        }

    @Test
    fun `GIVEN a Pro user WHEN clicking download THEN tracks it and downloads in the app language`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(
                series = loadedGenesis,
                isPro = true,
            )

            // When
            viewModel.onEvent(EpisodeSeriesUiEvent.OnDownloadClick(1))

            // Then
            assertEquals(listOf(genesisKey(1)), startedDownloads)
            assertTrue(commands.isEmpty())
            assertEquals(
                listOf(
                    "episode_download_started" to mapOf<String, Any>(
                        "book_id" to "gen",
                        "episode_number" to 1,
                        "language" to "en",
                    ),
                ),
                trackedEvents,
            )
        }

    @Test
    fun `GIVEN a Pro user in Portuguese WHEN clicking download THEN downloads the episode in Portuguese`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(
                series = loadedGenesis,
                isPro = true,
                appLanguage = Language.PORTUGUESE_BRAZIL,
            )

            // When
            viewModel.onEvent(EpisodeSeriesUiEvent.OnDownloadClick(2))

            // Then
            assertEquals(
                listOf(
                    EpisodeDownloadKeyModel(
                        bookId = BookId.GEN,
                        episode = 2,
                        language = Language.PORTUGUESE_BRAZIL,
                    ),
                ),
                startedDownloads,
            )
            assertEquals("pt-BR", trackedEvents.single().second["language"])
        }

    @Test
    fun `GIVEN a Pro user in a language the episode lacks WHEN clicking download THEN downloads it in English`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(
                series = loadedGenesis,
                isPro = true,
                appLanguage = Language.SPANISH,
            )

            // When
            viewModel.onEvent(EpisodeSeriesUiEvent.OnDownloadClick(1))

            // Then
            assertEquals(listOf(genesisKey(1)), startedDownloads)
        }

    @Test
    fun `GIVEN a free user WHEN downloading the free introduction THEN tracks the lock and opens the paywall`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(series = loadedGenesis)

            // When
            viewModel.onEvent(EpisodeSeriesUiEvent.OnDownloadClick(0))

            // Then
            assertTrue(startedDownloads.isEmpty())
            assertEquals(
                listOf<NavigationCommand>(NavigationCommand.Navigate(PaywallNavRoute(PaywallEntrySource.EPISODES))),
                commands,
            )
            assertEquals(
                listOf(
                    "episode_locked" to mapOf<String, Any>(
                        "book_id" to "gen",
                        "episode_number" to 0,
                        "reason" to "not_pro",
                        "source" to "download",
                    ),
                ),
                trackedEvents,
            )
        }

    @Test
    fun `GIVEN a Pro user WHEN clicking download on an episode the series does not have THEN does nothing`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(
                series = loadedGenesis,
                isPro = true,
            )

            // When
            viewModel.onEvent(EpisodeSeriesUiEvent.OnDownloadClick(42))

            // Then
            assertTrue(startedDownloads.isEmpty())
            assertTrue(trackedEvents.isEmpty())
            assertTrue(commands.isEmpty())
        }

    @Test
    fun `GIVEN the series loading WHEN clicking download THEN does nothing`() = viewModelStore.runTest {
        // Given
        prepareScenario(
            series = BookSeriesModel.Loading,
            isPro = true,
        )

        // When
        viewModel.onEvent(EpisodeSeriesUiEvent.OnDownloadClick(1))

        // Then
        assertTrue(startedDownloads.isEmpty())
        assertTrue(trackedEvents.isEmpty())
    }

    @Test
    fun `GIVEN a download under way WHEN clicking cancel THEN tracks the cancel and cancels it`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(
                series = loadedGenesis,
                downloadsModel = createDownloads(progress = mapOf(genesisKey(1) to 0.5f)),
            )

            // When
            viewModel.onEvent(EpisodeSeriesUiEvent.OnCancelDownloadClick(1))

            // Then
            assertEquals(listOf(genesisKey(1)), cancelledDownloads)
            assertEquals(
                listOf(
                    "episode_download_cancelled" to mapOf<String, Any>(
                        "book_id" to "gen",
                        "episode_number" to 1,
                        "language" to "en",
                    ),
                ),
                trackedEvents,
            )
        }

    @Test
    fun `GIVEN a loaded series WHEN clicking cancel on an episode it does not have THEN does nothing`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(series = loadedGenesis)

            // When
            viewModel.onEvent(EpisodeSeriesUiEvent.OnCancelDownloadClick(42))

            // Then
            assertTrue(cancelledDownloads.isEmpty())
            assertTrue(trackedEvents.isEmpty())
        }

    @Test
    fun `GIVEN a downloaded episode WHEN confirming its delete THEN tracks the series and deletes it`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(
                series = loadedGenesis,
                downloadsModel = createDownloads(downloads = listOf(createDownload(genesisKey(2)))),
            )

            // When
            viewModel.onEvent(EpisodeSeriesUiEvent.OnDeleteDownloadClick(2))

            // Then
            assertEquals(listOf(genesisKey(2)), deletedDownloads)
            assertEquals(
                listOf(
                    "episode_download_deleted" to mapOf<String, Any>(
                        "book_id" to "gen",
                        "episode_number" to 2,
                        "language" to "en",
                        "source" to "episode_series",
                    ),
                ),
                trackedEvents,
            )
        }

    @Test
    fun `GIVEN a download of another book WHEN deleting it from the list THEN deletes and tracks it once`() =
        viewModelStore.runTest {
            // Given
            val exodusKey = EpisodeDownloadKeyModel(
                bookId = BookId.EXO,
                episode = 3,
                language = Language.PORTUGUESE_BRAZIL,
            )
            prepareScenario(
                series = loadedGenesis,
                downloadsModel = createDownloads(downloads = listOf(createDownload(exodusKey))),
            )

            // When
            viewModel.onEvent(
                EpisodeSeriesUiEvent.OnDeleteListedDownloadClick(
                    bookId = BookId.EXO,
                    episodeNumber = 3,
                    language = Language.PORTUGUESE_BRAZIL,
                ),
            )

            // Then
            assertEquals(listOf(exodusKey), deletedDownloads)
            assertEquals(
                listOf(
                    "episode_download_deleted" to mapOf<String, Any>(
                        "book_id" to "exo",
                        "episode_number" to 3,
                        "language" to "pt-BR",
                        "source" to "downloads",
                    ),
                ),
                trackedEvents,
            )
        }

    @Test
    fun `GIVEN two downloads WHEN confirming delete all THEN tracks the count and deletes them all`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(
                series = loadedGenesis,
                downloadsModel = createDownloads(
                    downloads = listOf(
                        createDownload(genesisKey(1)),
                        createDownload(
                            EpisodeDownloadKeyModel(
                                bookId = BookId.EXO,
                                episode = 0,
                                language = Language.SPANISH,
                            ),
                        ),
                    ),
                ),
            )

            // When
            viewModel.onEvent(EpisodeSeriesUiEvent.OnDeleteAllDownloadsClick)

            // Then
            assertEquals(1, deletedAllCount)
            assertEquals(
                listOf("episode_downloads_deleted_all" to mapOf<String, Any>("count" to 2)),
                trackedEvents,
            )
        }

    @Test
    fun `GIVEN a loaded series WHEN clicking manage downloads THEN only tracks that the downloads opened`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(series = loadedGenesis)

            // When
            viewModel.onEvent(EpisodeSeriesUiEvent.OnManageDownloadsClick)

            // Then
            assertEquals(
                listOf("episode_downloads_opened" to mapOf<String, Any>("source" to "episode_series")),
                trackedEvents,
            )
            assertTrue(commands.isEmpty())
            assertTrue(deletedDownloads.isEmpty())
            assertEquals(0, deletedAllCount)
        }

    @Test
    fun `GIVEN a platform without downloads WHEN opening the series THEN offers no downloads list nor row downloads`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(
                series = loadedGenesis,
                downloadsModel = EpisodeDownloadsModel(
                    isSupported = false,
                    downloads = emptyList(),
                    progressByKey = emptyMap(),
                ),
            )

            // When
            val state = getLoadedState()

            // Then
            assertNull(state.downloads)
            assertTrue(
                state.parts
                    .flatMap(EpisodePartUiModel::rows)
                    .all { row -> row.download == EpisodeRowDownload.Hidden },
            )
        }

    @Test
    fun `GIVEN downloads of several books WHEN opening the series THEN lists them with names and total`() =
        viewModelStore.runTest {
            // Given
            val exodusKey = EpisodeDownloadKeyModel(
                bookId = BookId.EXO,
                episode = 3,
                language = Language.PORTUGUESE_BRAZIL,
            )
            prepareScenario(
                series = loadedGenesis,
                downloadsModel = createDownloads(
                    downloads = listOf(
                        createDownload(
                            key = exodusKey,
                            sizeBytes = 300,
                        ),
                        createDownload(
                            key = genesisKey(1),
                            sizeBytes = 200,
                        ),
                    ),
                ),
            )

            // When
            val downloadsList = getLoadedState().downloads

            // Then
            assertEquals(
                EpisodeDownloadsUiModel(
                    items = listOf(
                        EpisodeDownloadItemUiModel(
                            bookId = BookId.EXO,
                            bookName = "EXO",
                            episodeNumber = 3,
                            language = Language.PORTUGUESE_BRAZIL,
                            sizeBytes = 300,
                        ),
                        EpisodeDownloadItemUiModel(
                            bookId = BookId.GEN,
                            bookName = "Genesis",
                            episodeNumber = 1,
                            language = Language.ENGLISH,
                            sizeBytes = 200,
                        ),
                    ),
                    totalBytes = 500,
                ),
                downloadsList,
            )
            assertEquals(EpisodeRowDownload.Downloaded, findRow(1).download)
        }

    @Test
    fun `GIVEN a loaded series WHEN a download of one of its episodes progresses THEN shows the row downloading`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(series = loadedGenesis)

            // When
            downloads.value = createDownloads(progress = mapOf(genesisKey(2) to 0.5f))

            // Then
            assertEquals(EpisodeRowDownload.Downloading(50), findRow(2).download)
            assertEquals(EpisodeRowDownload.NotDownloaded, findRow(1).download)
        }

    @Test
    fun `GIVEN a loaded series WHEN its download fails for lack of storage THEN shows the no storage failure`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(series = loadedGenesis)

            // When
            downloadEvents.emit(
                EpisodeDownloadEventModel.Failed(
                    key = genesisKey(1),
                    isNoStorage = true,
                ),
            )

            // Then
            assertEquals(listOf<EpisodeSeriesUiAction>(EpisodeSeriesUiAction.ShowDownloadFailure(true)), actions)
        }

    @Test
    fun `GIVEN a loaded series WHEN its download fails for another reason THEN shows the download failure`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(series = loadedGenesis)

            // When
            downloadEvents.emit(
                EpisodeDownloadEventModel.Failed(
                    key = genesisKey(1),
                    isNoStorage = false,
                ),
            )

            // Then
            assertEquals(listOf<EpisodeSeriesUiAction>(EpisodeSeriesUiAction.ShowDownloadFailure(false)), actions)
        }

    @Test
    fun `GIVEN a player on screen WHEN a download of the series fails THEN still shows the download failure`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(series = loadedGenesis)
            shownEpisodePlayers.show()

            // When
            downloadEvents.emit(
                EpisodeDownloadEventModel.Failed(
                    key = genesisKey(1),
                    isNoStorage = true,
                ),
            )

            // Then
            assertEquals(listOf<EpisodeSeriesUiAction>(EpisodeSeriesUiAction.ShowDownloadFailure(true)), actions)
        }

    @Test
    fun `GIVEN a loaded series WHEN a download of another book fails THEN shows no download failure`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(series = loadedGenesis)

            // When
            downloadEvents.emit(
                EpisodeDownloadEventModel.Failed(
                    key = EpisodeDownloadKeyModel(
                        bookId = BookId.EXO,
                        episode = 1,
                        language = Language.ENGLISH,
                    ),
                    isNoStorage = true,
                ),
            )

            // Then
            assertTrue(actions.isEmpty())
        }

    @Test
    fun `GIVEN a series never celebrated WHEN its last episode is heard THEN keeps it pending unsaved`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(series = loadedGenesis)

            // When
            bookSeries.value = BookSeriesModel.Loaded(completedGenesis)

            // Then
            assertTrue(getLoadedState().isCompleted)
            assertEquals(3, getLoadedState().pendingCelebrationEpisodeCount)
            assertNull(celebratedCount.value)
            assertTrue(trackedEvents.none { (name, _) -> name == "episode_series_completed" })
        }

    @Test
    fun `GIVEN a pending celebration WHEN the screen reports it shown THEN saves it tracks it and clears it`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(series = BookSeriesModel.Loaded(completedGenesis))

            // When
            viewModel.onEvent(EpisodeSeriesUiEvent.OnSeriesCompletedShown(3))

            // Then
            assertEquals(3, celebratedCount.value)
            assertNull(getLoadedState().pendingCelebrationEpisodeCount)
            assertEquals(
                listOf(
                    "episode_series_completed" to mapOf<String, Any>(
                        "book_id" to "gen",
                        "episode_count" to 3,
                        "source" to "episode_series",
                    ),
                ),
                trackedEvents,
            )
        }

    @Test
    fun `GIVEN a series completed with no screen listening WHEN its state changes THEN keeps the celebration`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(series = loadedGenesis)
            bookSeries.value = BookSeriesModel.Loaded(completedGenesis)

            // When
            isProUser.value = true

            // Then
            assertEquals(3, getLoadedState().pendingCelebrationEpisodeCount)
            assertTrue(actions.isEmpty())
        }

    @Test
    fun `GIVEN a series celebrated with its episodes WHEN the last one is heard THEN nothing is pending`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(
                series = loadedGenesis,
                celebrated = 3,
            )

            // When
            bookSeries.value = BookSeriesModel.Loaded(completedGenesis)

            // Then
            assertTrue(getLoadedState().isCompleted)
            assertNull(getLoadedState().pendingCelebrationEpisodeCount)
            assertTrue(trackedEvents.isEmpty())
        }

    @Test
    fun `GIVEN a celebrated series with a new episode WHEN the new one is heard THEN celebrates the new count`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(
                series = BookSeriesModel.Loaded(
                    createGrownGenesis(isNewEpisodeFinished = false),
                ),
                celebrated = 3,
            )

            // When
            bookSeries.value = BookSeriesModel.Loaded(createGrownGenesis(isNewEpisodeFinished = true))

            // Then
            assertEquals(4, getLoadedState().pendingCelebrationEpisodeCount)
        }

    @Test
    fun `GIVEN a series not yet completed WHEN opening it THEN nothing is pending`() = viewModelStore.runTest {
        // Given
        prepareScenario(series = loadedGenesis)

        // When
        val state = getLoadedState()

        // Then
        assertFalse(state.isCompleted)
        assertNull(state.pendingCelebrationEpisodeCount)
        assertNull(celebratedCount.value)
    }

    @Test
    fun `GIVEN a free user WHEN marking a locked episode listened THEN saves it in the app language and tracks it`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(series = loadedGenesis)

            // When
            viewModel.onEvent(
                EpisodeSeriesUiEvent.OnListenedToggle(
                    episodeNumber = 1,
                    isListened = true,
                ),
            )

            // Then
            assertEquals(
                listOf(
                    Triple(
                        first = BookId.GEN,
                        second = 1,
                        third = Language.ENGLISH,
                    ),
                ),
                listenedMarks,
            )
            assertTrue(commands.isEmpty())
            assertEquals(
                listOf(
                    "episode_listened_toggled" to mapOf<String, Any>(
                        "book_id" to "gen",
                        "episode_number" to 1,
                        "is_listened" to true,
                        "source" to "episode_series",
                    ),
                ),
                trackedEvents,
            )
        }

    @Test
    fun `GIVEN the app in Portuguese WHEN marking an episode listened THEN saves it in Portuguese`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(
                series = loadedGenesis,
                appLanguage = Language.PORTUGUESE_BRAZIL,
            )

            // When
            viewModel.onEvent(
                EpisodeSeriesUiEvent.OnListenedToggle(
                    episodeNumber = 2,
                    isListened = true,
                ),
            )

            // Then
            assertEquals(
                listOf(
                    Triple(
                        first = BookId.GEN,
                        second = 2,
                        third = Language.PORTUGUESE_BRAZIL,
                    ),
                ),
                listenedMarks,
            )
        }

    @Test
    fun `GIVEN the app in a language the episode lacks WHEN marking it listened THEN saves it in English`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(
                series = loadedGenesis,
                appLanguage = Language.SPANISH,
            )

            // When
            viewModel.onEvent(
                EpisodeSeriesUiEvent.OnListenedToggle(
                    episodeNumber = 1,
                    isListened = true,
                ),
            )

            // Then
            assertEquals(
                listOf(
                    Triple(
                        first = BookId.GEN,
                        second = 1,
                        third = Language.ENGLISH,
                    ),
                ),
                listenedMarks,
            )
        }

    @Test
    fun `GIVEN an episode only in Portuguese WHEN marking it listened in English THEN saves it in Portuguese`() =
        viewModelStore.runTest {
            // Given
            val portugueseOnly = episode(
                number = 0,
                languages = mapOf(
                    Language.PORTUGUESE_BRAZIL to languageDetails(
                        title = "Introducao",
                        durationSeconds = 60,
                    ),
                ),
            )
            prepareScenario(
                series = BookSeriesModel.Loaded(
                    seriesProgress(
                        bookId = BookId.GEN,
                        episodes = listOf(portugueseOnly),
                    ),
                ),
            )

            // When
            viewModel.onEvent(
                EpisodeSeriesUiEvent.OnListenedToggle(
                    episodeNumber = 0,
                    isListened = true,
                ),
            )

            // Then
            assertEquals(
                listOf(
                    Triple(
                        first = BookId.GEN,
                        second = 0,
                        third = Language.PORTUGUESE_BRAZIL,
                    ),
                ),
                listenedMarks,
            )
        }

    @Test
    fun `GIVEN a loaded series WHEN marking listened an episode it does not have THEN saves and tracks nothing`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(series = loadedGenesis)

            // When
            viewModel.onEvent(
                EpisodeSeriesUiEvent.OnListenedToggle(
                    episodeNumber = 42,
                    isListened = true,
                ),
            )

            // Then
            assertTrue(listenedMarks.isEmpty())
            assertTrue(trackedEvents.isEmpty())
        }

    @Test
    fun `GIVEN an episode with no language WHEN marking it listened THEN saves and tracks nothing`() =
        viewModelStore.runTest {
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
            viewModel.onEvent(
                EpisodeSeriesUiEvent.OnListenedToggle(
                    episodeNumber = 0,
                    isListened = true,
                ),
            )

            // Then
            assertTrue(listenedMarks.isEmpty())
            assertTrue(trackedEvents.isEmpty())
        }

    @Test
    fun `GIVEN the episode paused midway in the player WHEN marking it not listened THEN keeps its position`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(series = BookSeriesModel.Loaded(completedGenesis))
            controller.setSession(
                session(
                    bookId = BookId.GEN,
                    episode = 0,
                    status = EpisodePlaybackStatusModel.PAUSED,
                    position = 90.seconds,
                ),
            )

            // When
            viewModel.onEvent(
                EpisodeSeriesUiEvent.OnListenedToggle(
                    episodeNumber = 0,
                    isListened = false,
                ),
            )

            // Then
            assertTrue(controller.seekPositions.isEmpty())
        }

    @Test
    fun `GIVEN the episode ended in the player WHEN marking it not listened THEN restarts the player`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(series = BookSeriesModel.Loaded(completedGenesis))
            controller.setSession(
                session(
                    bookId = BookId.GEN,
                    episode = 0,
                    status = EpisodePlaybackStatusModel.FINISHED,
                ),
            )

            // When
            viewModel.onEvent(
                EpisodeSeriesUiEvent.OnListenedToggle(
                    episodeNumber = 0,
                    isListened = false,
                ),
            )

            // Then
            assertEquals(listOf(Duration.ZERO), controller.seekPositions)
        }

    @Test
    fun `GIVEN another episode in the player WHEN marking one not listened THEN leaves the player`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(series = BookSeriesModel.Loaded(completedGenesis))
            controller.setSession(
                session(
                    bookId = BookId.GEN,
                    episode = 1,
                    status = EpisodePlaybackStatusModel.PLAYING,
                ),
            )

            // When
            viewModel.onEvent(
                EpisodeSeriesUiEvent.OnListenedToggle(
                    episodeNumber = 0,
                    isListened = false,
                ),
            )

            // Then
            assertTrue(controller.seekPositions.isEmpty())
        }

    @Test
    fun `GIVEN the series loading WHEN marking an episode listened THEN saves and tracks nothing`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(series = BookSeriesModel.Loading)

            // When
            viewModel.onEvent(
                EpisodeSeriesUiEvent.OnListenedToggle(
                    episodeNumber = 1,
                    isListened = true,
                ),
            )

            // Then
            assertTrue(listenedMarks.isEmpty())
            assertTrue(trackedEvents.isEmpty())
        }

    @Test
    fun `GIVEN a free user WHEN marking a locked episode not listened THEN clears it and tracks it`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(series = BookSeriesModel.Loaded(completedGenesis))

            // When
            viewModel.onEvent(
                EpisodeSeriesUiEvent.OnListenedToggle(
                    episodeNumber = 1,
                    isListened = false,
                ),
            )

            // Then
            assertEquals(listOf(BookId.GEN to 1), notListenedMarks)
            assertTrue(listenedMarks.isEmpty())
            assertTrue(commands.isEmpty())
            assertEquals(
                listOf(
                    "episode_listened_toggled" to mapOf<String, Any>(
                        "book_id" to "gen",
                        "episode_number" to 1,
                        "is_listened" to false,
                        "source" to "episode_series",
                    ),
                ),
                trackedEvents,
            )
        }

    @Test
    fun `GIVEN an episode with no language WHEN marking it not listened THEN still clears it`() =
        viewModelStore.runTest {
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
            viewModel.onEvent(
                EpisodeSeriesUiEvent.OnListenedToggle(
                    episodeNumber = 0,
                    isListened = false,
                ),
            )

            // Then
            assertEquals(listOf(BookId.GEN to 0), notListenedMarks)
        }

    @Test
    fun `GIVEN a listened toggle WHEN reading its analytics THEN the ViewModel tracks it by hand`() =
        viewModelStore.runTest {
            // Given
            val event = EpisodeSeriesUiEvent.OnListenedToggle(
                episodeNumber = 1,
                isListened = true,
            )

            // When
            val analytics = event.analytics

            // Then
            assertEquals(EventAnalytics.Track.Manual("episode_listened_toggled"), analytics)
        }

    @Test
    fun `GIVEN only the last episode unheard WHEN marking it listened THEN completes the series pending celebration`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(series = createGenesisFinishedUpTo(lastFinishedEpisode = 1))

            // When
            viewModel.onEvent(
                EpisodeSeriesUiEvent.OnListenedToggle(
                    episodeNumber = 2,
                    isListened = true,
                ),
            )

            // Then
            assertTrue(getLoadedState().isCompleted)
            assertEquals(3, getLoadedState().listenedCount)
            assertEquals(3, getLoadedState().pendingCelebrationEpisodeCount)
        }

    @Test
    fun `GIVEN an episode player on screen WHEN the series is completed THEN holds the celebration back`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(series = loadedGenesis)
            shownEpisodePlayers.show()

            // When
            bookSeries.value = BookSeriesModel.Loaded(completedGenesis)

            // Then
            assertTrue(getLoadedState().isCompleted)
            assertNull(getLoadedState().pendingCelebrationEpisodeCount)
        }

    @Test
    fun `GIVEN the player held the celebration back WHEN it hides without showing it THEN the series shows it`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(series = BookSeriesModel.Loaded(completedGenesis))
            shownEpisodePlayers.show()

            // When
            shownEpisodePlayers.hide()

            // Then
            assertEquals(3, getLoadedState().pendingCelebrationEpisodeCount)
        }

    @Test
    fun `GIVEN a celebrated completed series WHEN marking an episode not listened THEN it is no longer completed`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(
                series = BookSeriesModel.Loaded(completedGenesis),
                celebrated = 3,
            )

            // When
            viewModel.onEvent(
                EpisodeSeriesUiEvent.OnListenedToggle(
                    episodeNumber = 1,
                    isListened = false,
                ),
            )

            // Then
            assertFalse(getLoadedState().isCompleted)
            assertEquals(2, getLoadedState().listenedCount)
            assertNull(getLoadedState().pendingCelebrationEpisodeCount)
        }

    @Test
    fun `GIVEN a celebrated series unmarked WHEN marking the episode listened again THEN nothing is pending`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(
                series = BookSeriesModel.Loaded(completedGenesis),
                celebrated = 3,
            )
            viewModel.onEvent(
                EpisodeSeriesUiEvent.OnListenedToggle(
                    episodeNumber = 1,
                    isListened = false,
                ),
            )

            // When
            viewModel.onEvent(
                EpisodeSeriesUiEvent.OnListenedToggle(
                    episodeNumber = 1,
                    isListened = true,
                ),
            )

            // Then
            assertTrue(getLoadedState().isCompleted)
            assertNull(getLoadedState().pendingCelebrationEpisodeCount)
            assertEquals(3, celebratedCount.value)
        }

    @Test
    fun `GIVEN the player showed the celebration WHEN it hides THEN the series shows nothing`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(series = BookSeriesModel.Loaded(completedGenesis))
            shownEpisodePlayers.show()
            celebratedCount.value = 3

            // When
            shownEpisodePlayers.hide()

            // Then
            assertNull(getLoadedState().pendingCelebrationEpisodeCount)
        }

    @Test
    fun `GIVEN a series in Portuguese WHEN opening it THEN covers it with the introduction and shows each thumbnail`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(
                series = illustratedGenesis,
                appLanguage = Language.PORTUGUESE_BRAZIL,
            )

            // When
            val state = getLoadedState()

            // Then
            assertEquals(
                thumbnailUrl(
                    episode = 0,
                    language = Language.PORTUGUESE_BRAZIL,
                ),
                state.coverUrl,
            )
            assertEquals(
                listOf(
                    thumbnailUrl(
                        episode = 0,
                        language = Language.PORTUGUESE_BRAZIL,
                    ),
                    thumbnailUrl(
                        episode = 1,
                        language = Language.PORTUGUESE_BRAZIL,
                    ),
                ),
                state.parts.flatMap(EpisodePartUiModel::rows).map(EpisodeRowUiModel::thumbnailUrl),
            )
        }

    @Test
    fun `GIVEN a series in English WHEN the app language changes THEN shows the cover and thumbnails of the new one`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(series = illustratedGenesis)

            // When
            appLanguageFlow.value = Language.PORTUGUESE_BRAZIL

            // Then
            assertEquals(
                thumbnailUrl(
                    episode = 0,
                    language = Language.PORTUGUESE_BRAZIL,
                ),
                getLoadedState().coverUrl,
            )
            assertEquals(
                thumbnailUrl(
                    episode = 1,
                    language = Language.PORTUGUESE_BRAZIL,
                ),
                findRow(1).thumbnailUrl,
            )
        }

    @Test
    fun `GIVEN a loaded series WHEN its cover may move THEN changes nothing else`() = viewModelStore.runTest {
        // Given
        prepareScenario(series = loadedGenesis)
        val stateBefore = getLoadedState()

        // When
        areCoverAnimationsEnabled.value = true

        // Then
        assertFalse(stateBefore.areCoverAnimationsEnabled)
        assertEquals(stateBefore.copy(areCoverAnimationsEnabled = true), getLoadedState())
    }

    @Test
    fun `GIVEN a series not published WHEN its cover may move THEN keeps NotPublished`() = viewModelStore.runTest {
        // Given
        prepareScenario(series = BookSeriesModel.NotPublished)

        // When
        areCoverAnimationsEnabled.value = true

        // Then
        assertEquals(EpisodeSeriesUiState.NotPublished, viewModel.uiState.value)
    }

    private fun genesisKey(episode: Int): EpisodeDownloadKeyModel = EpisodeDownloadKeyModel(
        bookId = BookId.GEN,
        episode = episode,
        language = Language.ENGLISH,
    )

    private fun createDownload(
        key: EpisodeDownloadKeyModel,
        sizeBytes: Long = 100,
    ): EpisodeDownloadModel = EpisodeDownloadModel(
        key = key,
        version = 1,
        sizeBytes = sizeBytes,
        downloadedAtEpochMillis = 0,
    )

    private fun createDownloads(
        downloads: List<EpisodeDownloadModel> = emptyList(),
        progress: Map<EpisodeDownloadKeyModel, Float> = emptyMap(),
    ): EpisodeDownloadsModel = EpisodeDownloadsModel(
        isSupported = true,
        downloads = downloads,
        progressByKey = progress,
    )

    private fun createGrownGenesis(isNewEpisodeFinished: Boolean): EpisodeSeriesProgressModel = seriesProgress(
        bookId = BookId.GEN,
        episodes = (0..3).map(::episode),
        progress = (0..3)
            .filter { number -> number < 3 || isNewEpisodeFinished }
            .map { number ->
                progress(
                    episode = number,
                    isFinished = true,
                )
            },
    )

    private fun updateProgress(transform: (List<EpisodeProgressModel>) -> List<EpisodeProgressModel>) {
        val loaded = bookSeries.value as? BookSeriesModel.Loaded ?: return
        bookSeries.value = BookSeriesModel.Loaded(
            loaded.seriesProgress.copy(progress = transform(loaded.seriesProgress.progress)),
        )
    }

    private fun createGenesisFinishedUpTo(lastFinishedEpisode: Int): BookSeriesModel = BookSeriesModel.Loaded(
        genesis.copy(
            progress = (0..lastFinishedEpisode).map { number ->
                progress(
                    episode = number,
                    isFinished = true,
                )
            },
        ),
    )

    private fun getLoadedState(): EpisodeSeriesUiState.Loaded = viewModel.uiState.value as EpisodeSeriesUiState.Loaded

    private fun findRow(number: Int): EpisodeRowUiModel = getLoadedState()
        .parts
        .flatMap(EpisodePartUiModel::rows)
        .single { row -> row.number == number }

    private fun TestScope.prepareScenario(
        series: BookSeriesModel,
        isPro: Boolean = false,
        isPlayerScreenAvailable: Boolean = false,
        appLanguage: Language = Language.ENGLISH,
        celebrated: Int? = null,
        downloadsModel: EpisodeDownloadsModel = createDownloads(),
    ) {
        bookSeries = MutableStateFlow(series)
        isProUser = MutableStateFlow(isPro)
        appLanguageFlow = MutableStateFlow(appLanguage)
        controller = FakeEpisodePlaybackController()
        commands = mutableListOf()
        actions = mutableListOf()
        trackedEvents = mutableListOf()
        observedBookIds = mutableListOf()
        val navigator = Navigator()
        val trackEvent = TrackEvent { name, params -> trackedEvents += name to params }
        val languagePicker = EpisodeLanguagePicker()
        val continueSelector = ContinueEpisodeSelector()
        val accessGate = EpisodeAccessGate(
            getAuthenticatedUserId = { "user-1" },
            navigator = navigator,
            trackEvent = trackEvent,
        )
        downloads = MutableStateFlow(downloadsModel)
        downloadEvents = MutableSharedFlow()
        celebratedCount = MutableStateFlow(celebrated)
        shownEpisodePlayers = ShownEpisodePlayers()
        startedDownloads = mutableListOf()
        cancelledDownloads = mutableListOf()
        deletedDownloads = mutableListOf()
        listenedMarks = mutableListOf()
        notListenedMarks = mutableListOf()
        deletedAllCount = 0
        backgroundScope.launch { navigator.commands.collect { command -> commands += command } }
        viewModel = viewModelStore.create(EpisodeSeriesViewModel::class) {
            EpisodeSeriesViewModel(
                route = route,
                progressSummarizer = SeriesProgressSummarizer(),
                continueSelector = continueSelector,
                partGrouper = EpisodePartGrouper(),
                rowMapper = EpisodeRowMapper(languagePicker),
                playbackRequester = EpisodePlaybackRequester(
                    accessGate = accessGate,
                    playbackStarter = EpisodePlaybackStarter(
                        playbackController = controller,
                        languagePicker = languagePicker,
                        isPlayerScreenAvailable = { isPlayerScreenAvailable },
                        trackEvent = trackEvent,
                    ),
                    navigator = navigator,
                    isPlayerScreenAvailable = { isPlayerScreenAvailable },
                    trackEvent = trackEvent,
                ),
                failureWatcher = EpisodePlaybackFailureWatcher(controller),
                downloadActions = EpisodeDownloadActions(
                    accessGate = accessGate,
                    startEpisodeDownload = { key -> startedDownloads.add(key) },
                    cancelEpisodeDownload = { key -> cancelledDownloads += key },
                    deleteEpisodeDownload = { key -> deletedDownloads += key },
                    deleteAllEpisodeDownloads = {
                        deletedAllCount++
                        emptyList()
                    },
                    trackEvent = trackEvent,
                ),
                listenedActions = EpisodeListenedActions(
                    markEpisodeListened = { bookId, episode, language ->
                        listenedMarks += Triple(
                            first = bookId,
                            second = episode,
                            third = language,
                        )
                        updateProgress { progress ->
                            progress.filterNot { item -> item.episode == episode && item.language == language } +
                                progress(
                                    episode = episode,
                                    language = language,
                                    isFinished = true,
                                )
                        }
                    },
                    markEpisodeNotListened = { bookId, episode ->
                        notListenedMarks += bookId to episode
                        updateProgress { progress -> progress.filterNot { item -> item.episode == episode } }
                    },
                    trackEvent = trackEvent,
                ),
                languagePicker = languagePicker,
                navigator = navigator,
                trackEvent = trackEvent,
                observeBookSeries = { bookId ->
                    observedBookIds += bookId
                    bookSeries
                },
                localeObserver = EpisodeLocaleObserver(
                    getAppLanguageFlow = { appLanguageFlow },
                    loadEpisodeBookNames = { mapOf(BookId.GEN to "Genesis") },
                ),
                observeIsProUser = { isProUser },
                playbackController = controller,
                observeEpisodeDownloads = { downloads },
                observeEpisodeDownloadEvents = { downloadEvents },
                shownEpisodePlayers = shownEpisodePlayers,
                celebrator = SeriesCompletionCelebrator(
                    shownCelebrations = ShownSeriesCelebrations(),
                    observeCelebratedEpisodeCount = { celebratedCount },
                    markSeriesCelebrated = { _, episodeCount -> celebratedCount.value = episodeCount },
                    trackEvent = trackEvent,
                ),
                observeSeriesCoverAnimationsEnabled = { areCoverAnimationsEnabled },
            )
        }
        backgroundScope.launch { viewModel.uiAction.collect { action -> actions += action } }
    }
}
