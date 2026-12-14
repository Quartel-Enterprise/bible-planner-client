package com.quare.bibleplanner.feature.episodes.presentation.viewmodel

import com.quare.bibleplanner.core.chapterlistening.domain.audio.ListeningAudioOwner
import com.quare.bibleplanner.core.chapterlistening.domain.model.EpisodePlaybackSessionModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.EpisodePlaybackStatusModel
import com.quare.bibleplanner.core.episodes.domain.model.SceneMotionModel
import com.quare.bibleplanner.core.episodes.domain.model.TimelineSceneModel
import com.quare.bibleplanner.core.model.NavigationCommand
import com.quare.bibleplanner.core.model.Navigator
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.model.navigation.AppBackStack
import com.quare.bibleplanner.core.model.route.EpisodePlayerNavRoute
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsEventNames
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsParams
import com.quare.bibleplanner.core.provider.analytics.domain.usecase.TrackEvent
import com.quare.bibleplanner.feature.episodes.ENGLISH_DURATION_SECONDS
import com.quare.bibleplanner.feature.episodes.FakeEpisodePlaybackController
import com.quare.bibleplanner.feature.episodes.media
import com.quare.bibleplanner.feature.episodes.presentation.helper.ShownEpisodePlayers
import com.quare.bibleplanner.feature.episodes.presentation.mapper.EpisodeMiniPlayerUiModelMapper
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeArtworkUiModel
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeMiniPlayerUiEvent
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeMiniPlayerUiModel
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodePlayerStatus
import com.quare.bibleplanner.feature.episodes.session
import com.quare.bibleplanner.feature.episodes.timeline
import com.quare.bibleplanner.ui.testing.viewmodel.ViewModelTestStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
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
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.seconds

@OptIn(ExperimentalCoroutinesApi::class)
internal class EpisodeMiniPlayerViewModelTest {
    private val testDispatcher = UnconfinedTestDispatcher()
    private val viewModelStore = ViewModelTestStore(testDispatcher)
    private val firstScene = TimelineSceneModel(
        imageUrl = "https://example.test/garden.webp?grant=abc",
        imageCacheKey = "episodes/garden.webp",
        motion = SceneMotionModel.ZOOM_IN,
        fromSeconds = 0.0,
        toSeconds = 10.0,
    )
    private val secondScene = firstScene.copy(
        imageUrl = "https://example.test/river.webp?grant=abc",
        imageCacheKey = "episodes/river.webp",
        fromSeconds = 10.0,
        toSeconds = 20.0,
    )

    private lateinit var viewModel: EpisodeMiniPlayerViewModel
    private lateinit var controller: FakeEpisodePlaybackController
    private lateinit var shownEpisodePlayers: ShownEpisodePlayers
    private lateinit var isEnabled: MutableStateFlow<Boolean>
    private lateinit var activeOwner: MutableStateFlow<ListeningAudioOwner?>
    private lateinit var commands: MutableList<NavigationCommand>
    private lateinit var appBackStack: AppBackStack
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
    fun `GIVEN no episode playing WHEN observing THEN hides the player`() = viewModelStore.runTest {
        // Given
        prepareScenario(session = null)

        // When
        val player = viewModel.uiState.value.player

        // Then
        assertNull(player)
    }

    @Test
    fun `GIVEN an episode playing WHEN observing THEN shows its titles artwork and progress`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(session = genesisSession(status = EpisodePlaybackStatusModel.PLAYING))

            // When
            val player = viewModel.uiState.value.player

            // Then
            assertEquals(
                EpisodeMiniPlayerUiModel(
                    bookId = BookId.GEN,
                    episodeNumber = 1,
                    title = "Episode 1",
                    seriesTitle = "GEN",
                    artwork = EpisodeArtworkUiModel(
                        imageUrl = firstScene.imageUrl,
                        cacheKey = firstScene.imageCacheKey,
                    ),
                    status = EpisodePlayerStatus.PLAYING,
                    progress = 0.25f,
                    remainingSeconds = 450,
                ),
                player,
            )
        }

    @Test
    fun `GIVEN an episode whose files are still loading WHEN observing THEN shows it without artwork`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(
                session = genesisSession(status = EpisodePlaybackStatusModel.PREPARING).copy(media = null),
            )

            // When
            val player = viewModel.uiState.value.player

            // Then
            assertNull(player?.artwork)
            assertEquals(EpisodePlayerStatus.LOADING, player?.status)
        }

    @Test
    fun `GIVEN an episode that could not load WHEN observing THEN shows it without progress`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(session = genesisSession(status = EpisodePlaybackStatusModel.UNAVAILABLE))

            // When
            val player = viewModel.uiState.value.player

            // Then
            assertEquals(EpisodePlayerStatus.FAILED, player?.status)
            assertNull(player?.progress)
        }

    @Test
    fun `GIVEN an episode playing WHEN its player shows THEN hides the mini player`() = viewModelStore.runTest {
        // Given
        prepareScenario(session = genesisSession(status = EpisodePlaybackStatusModel.PLAYING))

        // When
        shownEpisodePlayers.show()

        // Then
        assertNull(viewModel.uiState.value.player)
    }

    @Test
    fun `GIVEN the player shown WHEN it hides THEN shows the mini player again`() = viewModelStore.runTest {
        // Given
        prepareScenario(session = genesisSession(status = EpisodePlaybackStatusModel.PLAYING))
        shownEpisodePlayers.show()

        // When
        shownEpisodePlayers.hide()

        // Then
        assertEquals(
            1,
            viewModel.uiState.value.player
                ?.episodeNumber,
        )
    }

    @Test
    fun `GIVEN episodes switched off WHEN an episode plays THEN hides the player`() = viewModelStore.runTest {
        // Given
        prepareScenario(
            session = null,
            isEpisodesEnabled = false,
        )

        // When
        controller.setSession(genesisSession(status = EpisodePlaybackStatusModel.PLAYING))

        // Then
        assertNull(viewModel.uiState.value.player)
    }

    @Test
    fun `GIVEN a paused episode WHEN a chapter takes the audio THEN hides the player`() = viewModelStore.runTest {
        // Given
        prepareScenario(session = genesisSession(status = EpisodePlaybackStatusModel.PAUSED))

        // When
        activeOwner.value = ListeningAudioOwner.CHAPTER

        // Then
        assertNull(viewModel.uiState.value.player)
    }

    @Test
    fun `GIVEN an episode playing WHEN episodes are switched off THEN stops it`() = viewModelStore.runTest {
        // Given
        prepareScenario(session = genesisSession(status = EpisodePlaybackStatusModel.PLAYING))

        // When
        isEnabled.value = false

        // Then
        assertEquals(1, controller.stopCount)
        assertNull(viewModel.uiState.value.player)
    }

    @Test
    fun `GIVEN an episode playing and episodes off from the start WHEN observing THEN keeps it playing hidden`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(
                session = genesisSession(status = EpisodePlaybackStatusModel.PLAYING),
                isEpisodesEnabled = false,
            )

            // When
            val player = viewModel.uiState.value.player

            // Then
            assertNull(player)
            assertEquals(0, controller.stopCount)
        }

    @Test
    fun `GIVEN an episode playing WHEN tapping the card THEN opens its player and tracks it`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(session = genesisSession(status = EpisodePlaybackStatusModel.PLAYING))

            // When
            viewModel.onEvent(EpisodeMiniPlayerUiEvent.OnClick)

            // Then
            assertEquals<List<NavigationCommand>>(
                listOf(
                    NavigationCommand.NavigateOrPopTo(
                        EpisodePlayerNavRoute(
                            bookId = BookId.GEN.name,
                            episodeNumber = 1,
                        ),
                    ),
                ),
                commands,
            )
            assertEquals(0, controller.toggleCount)
            assertEquals(
                listOf(
                    AnalyticsEventNames.EPISODE_MINI_PLAYER_CLICKED to mapOf<String, Any>(
                        AnalyticsParams.BOOK_ID to "gen",
                        AnalyticsParams.EPISODE_NUMBER to 1,
                        AnalyticsParams.TARGET to "player",
                    ),
                ),
                trackedEvents,
            )
        }

    @Test
    fun `GIVEN a player opened on an earlier episode of the book WHEN tapping the card THEN shows that player again`() =
        viewModelStore.runTest {
            // Given
            val openPlayer = EpisodePlayerNavRoute(
                bookId = BookId.GEN.name,
                episodeNumber = 0,
            )
            prepareScenario(
                session = genesisSession(status = EpisodePlaybackStatusModel.PLAYING),
                openRoutes = listOf(
                    openPlayer,
                    EpisodePlayerNavRoute(
                        bookId = BookId.EXO.name,
                        episodeNumber = 1,
                    ),
                ),
            )

            // When
            viewModel.onEvent(EpisodeMiniPlayerUiEvent.OnClick)

            // Then
            assertEquals<List<NavigationCommand>>(listOf(NavigationCommand.NavigateOrPopTo(openPlayer)), commands)
        }

    @Test
    fun `GIVEN no player screen on the platform WHEN tapping the card THEN plays or pauses the episode`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(
                session = genesisSession(status = EpisodePlaybackStatusModel.PLAYING),
                isPlayerScreenAvailable = false,
            )

            // When
            viewModel.onEvent(EpisodeMiniPlayerUiEvent.OnClick)

            // Then
            assertTrue(commands.isEmpty())
            assertEquals(1, controller.toggleCount)
            assertEquals(
                listOf<Any>("playback"),
                trackedEvents.mapNotNull { (_, params) -> params[AnalyticsParams.TARGET] },
            )
        }

    @Test
    fun `GIVEN nothing playing WHEN tapping the card THEN does nothing`() = viewModelStore.runTest {
        // Given
        prepareScenario(session = null)

        // When
        viewModel.onEvent(EpisodeMiniPlayerUiEvent.OnClick)

        // Then
        assertTrue(commands.isEmpty())
        assertTrue(trackedEvents.isEmpty())
    }

    @Test
    fun `GIVEN each state of the episode WHEN tapping play pause THEN toggles it and tracks the control`() =
        viewModelStore.runTest {
            // Given
            val statuses = listOf(
                EpisodePlaybackStatusModel.PLAYING,
                EpisodePlaybackStatusModel.PAUSED,
                EpisodePlaybackStatusModel.UNAVAILABLE,
                EpisodePlaybackStatusModel.FINISHED,
            )
            prepareScenario(session = null)

            // When
            statuses.forEach { status ->
                controller.setSession(genesisSession(status = status))
                viewModel.onEvent(EpisodeMiniPlayerUiEvent.OnPlayPauseClick)
            }

            // Then
            assertEquals(statuses.size, controller.toggleCount)
            assertEquals(
                listOf<Any>("pause", "play", "retry", "replay"),
                trackedEvents.map { (_, params) -> params.getValue(AnalyticsParams.CONTROL) },
            )
        }

    @Test
    fun `GIVEN nothing playing WHEN tapping play pause THEN does nothing and tracks nothing`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(session = null)

            // When
            viewModel.onEvent(EpisodeMiniPlayerUiEvent.OnPlayPauseClick)

            // Then
            assertEquals(0, controller.toggleCount)
            assertTrue(trackedEvents.isEmpty())
        }

    @Test
    fun `GIVEN an episode playing WHEN skipping forward THEN skips and tracks it`() = viewModelStore.runTest {
        // Given
        prepareScenario(session = genesisSession(status = EpisodePlaybackStatusModel.PLAYING))

        // When
        viewModel.onEvent(EpisodeMiniPlayerUiEvent.OnSkipForwardClick)

        // Then
        assertEquals(1, controller.skipForwardCount)
        assertEquals(
            listOf(
                AnalyticsEventNames.EPISODE_MINI_PLAYER_CONTROL_CLICKED to mapOf<String, Any>(
                    AnalyticsParams.CONTROL to "skip_forward",
                ),
            ),
            trackedEvents,
        )
    }

    @Test
    fun `GIVEN an episode playing WHEN closing the mini player THEN stops the episode and tracks it`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(session = genesisSession(status = EpisodePlaybackStatusModel.PLAYING))

            // When
            viewModel.onEvent(EpisodeMiniPlayerUiEvent.OnCloseClick)

            // Then
            assertEquals(1, controller.stopCount)
            assertEquals(listOf(AnalyticsEventNames.EPISODE_MINI_PLAYER_CLOSED), trackedEvents.map { it.first })
        }

    private fun genesisSession(status: EpisodePlaybackStatusModel): EpisodePlaybackSessionModel = session(
        bookId = BookId.GEN,
        episode = 1,
        status = status,
        position = (ENGLISH_DURATION_SECONDS / 4).seconds,
        media = media(timeline(lines = emptyList()).copy(scenes = listOf(firstScene, secondScene))),
    )

    private fun TestScope.prepareScenario(
        session: EpisodePlaybackSessionModel?,
        isEpisodesEnabled: Boolean = true,
        isPlayerScreenAvailable: Boolean = true,
        openRoutes: List<EpisodePlayerNavRoute> = emptyList(),
    ) {
        appBackStack = AppBackStack()
        openRoutes.forEach { route -> appBackStack.execute(NavigationCommand.Navigate(route)) }
        controller = FakeEpisodePlaybackController()
        controller.setSession(session)
        shownEpisodePlayers = ShownEpisodePlayers()
        isEnabled = MutableStateFlow(isEpisodesEnabled)
        activeOwner = MutableStateFlow(ListeningAudioOwner.EPISODE)
        commands = mutableListOf()
        trackedEvents = mutableListOf()
        val navigator = Navigator()
        backgroundScope.launch { navigator.commands.collect { command -> commands += command } }
        viewModel = viewModelStore.create(EpisodeMiniPlayerViewModel::class) {
            EpisodeMiniPlayerViewModel(
                playbackController = controller,
                navigator = navigator,
                appBackStack = appBackStack,
                isPlayerScreenAvailable = { isPlayerScreenAvailable },
                shownEpisodePlayers = shownEpisodePlayers,
                uiModelMapper = EpisodeMiniPlayerUiModelMapper(),
                observeAreEpisodesAvailable = { isEnabled },
                observeActiveListeningOwner = { activeOwner },
                trackEvent = TrackEvent { name, params -> trackedEvents += name to params },
            )
        }
    }
}
