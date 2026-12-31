package com.quare.bibleplanner.feature.episodes.presentation.viewmodel

import com.quare.bibleplanner.core.chapterlistening.domain.audio.ListeningAudioOwner
import com.quare.bibleplanner.core.chapterlistening.domain.model.EpisodePlaybackSessionModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.EpisodePlaybackStatusModel
import com.quare.bibleplanner.core.chapterlistening.testing.FakeEpisodePlaybackController
import com.quare.bibleplanner.core.chapterlistening.testing.session
import com.quare.bibleplanner.core.episodes.domain.model.ActiveSceneModel
import com.quare.bibleplanner.core.episodes.domain.model.SceneMotionModel
import com.quare.bibleplanner.core.episodes.domain.model.TimelineSceneModel
import com.quare.bibleplanner.core.episodes.domain.resolver.TimelineResolver
import com.quare.bibleplanner.core.episodes.testing.ENGLISH_DURATION_SECONDS
import com.quare.bibleplanner.core.episodes.testing.media
import com.quare.bibleplanner.core.episodes.testing.timeline
import com.quare.bibleplanner.core.model.AppForegroundStateHolder
import com.quare.bibleplanner.core.model.NavigationCommand
import com.quare.bibleplanner.core.model.Navigator
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.model.navigation.AppBackStack
import com.quare.bibleplanner.core.model.route.EpisodePlayerNavRoute
import com.quare.bibleplanner.core.presentation.testing.ViewModelTestStore
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsEventNames
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsParams
import com.quare.bibleplanner.core.provider.analytics.domain.usecase.TrackEvent
import com.quare.bibleplanner.feature.episodes.presentation.helper.EpisodeMiniPlayerPlacementResolver
import com.quare.bibleplanner.feature.episodes.presentation.helper.EpisodeStageChoices
import com.quare.bibleplanner.feature.episodes.presentation.helper.ShownEpisodePlayers
import com.quare.bibleplanner.feature.episodes.presentation.mapper.EpisodeMiniPlayerUiModelMapper
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeMiniPlayerCorner
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeMiniPlayerDragModel
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeMiniPlayerPlacement
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeMiniPlayerUiEvent
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeMiniPlayerUiModel
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodePlayerStatus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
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
        toSeconds = 300.0,
    )
    private val secondScene = firstScene.copy(
        imageUrl = "https://example.test/river.webp?grant=abc",
        imageCacheKey = "episodes/river.webp",
        fromSeconds = 300.0,
        toSeconds = 600.0,
    )
    private val frameTick = 100.milliseconds
    private val positionInSecondScene = 450.seconds

    private lateinit var viewModel: EpisodeMiniPlayerViewModel
    private lateinit var controller: FakeEpisodePlaybackController
    private lateinit var shownEpisodePlayers: ShownEpisodePlayers
    private lateinit var stageChoices: EpisodeStageChoices
    private lateinit var activeOwner: MutableStateFlow<ListeningAudioOwner?>
    private lateinit var commands: MutableList<NavigationCommand>
    private lateinit var appBackStack: AppBackStack
    private lateinit var trackedEvents: MutableList<Pair<String, Map<String, Any>>>
    private lateinit var appForegroundStateHolder: AppForegroundStateHolder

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
    fun `GIVEN an episode playing WHEN observing THEN shows its titles scene and progress`() = viewModelStore.runTest {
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
                scenes = listOf(
                    ActiveSceneModel(
                        scene = firstScene,
                        progress = 0.5,
                    ),
                ),
                isAudioOnly = false,
                thumbnailUrl = null,
                status = EpisodePlayerStatus.PLAYING,
                progress = 0.25f,
            ),
            player,
        )
    }

    @Test
    fun `GIVEN an episode playing WHEN turning audio only on THEN the mini player follows it`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(session = genesisSession(status = EpisodePlaybackStatusModel.PLAYING))

            // When
            stageChoices.setAudioOnly(true)

            // Then
            assertEquals(
                true,
                viewModel.uiState.value.player
                    ?.isAudioOnly,
            )
        }

    @Test
    fun `GIVEN an episode whose files are still loading WHEN observing THEN shows it without scenes`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(
                session = genesisSession(status = EpisodePlaybackStatusModel.PREPARING).copy(media = null),
            )

            // When
            val player = viewModel.uiState.value.player

            // Then
            assertEquals(emptyList(), player?.scenes)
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
    fun `GIVEN a paused episode WHEN a chapter takes the audio THEN hides the player`() = viewModelStore.runTest {
        // Given
        prepareScenario(session = genesisSession(status = EpisodePlaybackStatusModel.PAUSED))

        // When
        activeOwner.value = ListeningAudioOwner.CHAPTER

        // Then
        assertNull(viewModel.uiState.value.player)
    }

    @Test
    fun `GIVEN an episode playing in front WHEN a frame passes THEN shows the progress at the live position`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(
                session = genesisSession(status = EpisodePlaybackStatusModel.PLAYING),
                isForeground = true,
            )
            controller.currentPosition = 300.seconds

            // When
            advanceTimeBy(frameTick)
            runCurrent()

            // Then
            assertEquals(
                0.5f,
                viewModel.uiState.value.player
                    ?.progress,
            )
        }

    @Test
    fun `GIVEN an episode playing in front WHEN the position passes the first scene THEN shows the second`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(
                session = genesisSession(status = EpisodePlaybackStatusModel.PLAYING),
                isForeground = true,
            )
            controller.currentPosition = positionInSecondScene

            // When
            advanceTimeBy(frameTick)
            runCurrent()

            // Then
            assertEquals(
                listOf(
                    ActiveSceneModel(
                        scene = secondScene,
                        progress = 0.5,
                    ),
                ),
                viewModel.uiState.value.player
                    ?.scenes,
            )
        }

    @Test
    fun `GIVEN a live position past the end of the episode WHEN a frame passes THEN clamps the progress to the end`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(
                session = genesisSession(status = EpisodePlaybackStatusModel.PLAYING),
                isForeground = true,
            )
            controller.currentPosition = 700.seconds

            // When
            advanceTimeBy(frameTick)
            runCurrent()

            // Then
            assertEquals(
                1f,
                viewModel.uiState.value.player
                    ?.progress,
            )
        }

    @Test
    fun `GIVEN an episode playing in the background WHEN the position moves on THEN keeps the last scenes`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(session = genesisSession(status = EpisodePlaybackStatusModel.PLAYING))
            controller.currentPosition = positionInSecondScene

            // When
            advanceTimeBy(1.seconds)
            runCurrent()

            // Then
            assertEquals(
                listOf(firstScene),
                viewModel.uiState.value.player
                    ?.scenes
                    ?.map(ActiveSceneModel::scene),
            )
            assertEquals(
                0.25f,
                viewModel.uiState.value.player
                    ?.progress,
            )
        }

    @Test
    fun `GIVEN an episode playing in front WHEN the app goes to the background THEN stops following the position`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(
                session = genesisSession(status = EpisodePlaybackStatusModel.PLAYING),
                isForeground = true,
            )

            // When
            appForegroundStateHolder.onBackgrounded()
            controller.currentPosition = positionInSecondScene
            advanceTimeBy(1.seconds)
            runCurrent()

            // Then
            assertEquals(
                listOf(firstScene),
                viewModel.uiState.value.player
                    ?.scenes
                    ?.map(ActiveSceneModel::scene),
            )
        }

    @Test
    fun `GIVEN an episode playing in the background WHEN the app comes to the front THEN follows the position again`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(session = genesisSession(status = EpisodePlaybackStatusModel.PLAYING))
            appForegroundStateHolder.onForegrounded()
            controller.currentPosition = positionInSecondScene

            // When
            advanceTimeBy(frameTick)
            runCurrent()

            // Then
            assertEquals(
                listOf(secondScene),
                viewModel.uiState.value.player
                    ?.scenes
                    ?.map(ActiveSceneModel::scene),
            )
        }

    @Test
    fun `GIVEN a paused episode with the app in front WHEN time passes THEN keeps the scenes it showed`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(
                session = genesisSession(status = EpisodePlaybackStatusModel.PAUSED),
                isForeground = true,
            )
            controller.currentPosition = positionInSecondScene

            // When
            advanceTimeBy(1.seconds)
            runCurrent()

            // Then
            assertEquals(
                listOf(firstScene),
                viewModel.uiState.value.player
                    ?.scenes
                    ?.map(ActiveSceneModel::scene),
            )
        }

    @Test
    fun `GIVEN an episode playing with the app in front WHEN its player shows THEN hides the mini player`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(
                session = genesisSession(status = EpisodePlaybackStatusModel.PLAYING),
                isForeground = true,
            )

            // When
            shownEpisodePlayers.show()
            advanceTimeBy(frameTick)
            runCurrent()

            // Then
            assertNull(viewModel.uiState.value.player)
        }

    @Test
    fun `GIVEN an episode playing with the app in front WHEN a chapter takes the audio THEN hides the player`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(
                session = genesisSession(status = EpisodePlaybackStatusModel.PLAYING),
                isForeground = true,
            )

            // When
            activeOwner.value = ListeningAudioOwner.CHAPTER
            advanceTimeBy(frameTick)
            runCurrent()

            // Then
            assertNull(viewModel.uiState.value.player)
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
    fun `GIVEN an episode playing WHEN bringing its sound back THEN tracks the unmute and plays on`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(session = genesisSession(status = EpisodePlaybackStatusModel.PLAYING))

            // When
            viewModel.onEvent(EpisodeMiniPlayerUiEvent.OnUnmuteClick)

            // Then
            assertEquals(
                listOf(
                    AnalyticsEventNames.EPISODE_MINI_PLAYER_CONTROL_CLICKED to
                        mapOf<String, Any>(AnalyticsParams.CONTROL to "unmute"),
                ),
                trackedEvents,
            )
            assertEquals(0, controller.toggleCount)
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

    @Test
    fun `GIVEN a new mini player WHEN observing THEN rests undocked in the bottom end corner`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(session = genesisSession(status = EpisodePlaybackStatusModel.PLAYING))

            // When
            val placement = viewModel.uiState.value.placement

            // Then
            assertEquals(
                EpisodeMiniPlayerPlacement(
                    corner = EpisodeMiniPlayerCorner.BOTTOM_END,
                    isDocked = false,
                ),
                placement,
            )
        }

    @Test
    fun `GIVEN an episode playing WHEN letting go of a drag in the top start THEN rests there and tracks the move`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(session = genesisSession(status = EpisodePlaybackStatusModel.PLAYING))
            val drag = topStartDrag()

            // When
            viewModel.onEvent(EpisodeMiniPlayerUiEvent.OnDragEnd(drag))

            // Then
            assertEquals(
                EpisodeMiniPlayerPlacement(
                    corner = EpisodeMiniPlayerCorner.TOP_START,
                    isDocked = false,
                ),
                viewModel.uiState.value.placement,
            )
            assertEquals(
                listOf(
                    AnalyticsEventNames.EPISODE_MINI_PLAYER_MOVED to mapOf<String, Any>(
                        AnalyticsParams.CORNER to "top_start",
                        AnalyticsParams.IS_DOCKED to "false",
                    ),
                ),
                trackedEvents,
            )
        }

    @Test
    fun `GIVEN an episode playing WHEN flinging the video past the left edge THEN docks it and tracks the move`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(session = genesisSession(status = EpisodePlaybackStatusModel.PLAYING))
            val drag = leftDockDrag()

            // When
            viewModel.onEvent(EpisodeMiniPlayerUiEvent.OnDragEnd(drag))

            // Then
            assertEquals(
                EpisodeMiniPlayerPlacement(
                    corner = EpisodeMiniPlayerCorner.BOTTOM_START,
                    isDocked = true,
                ),
                viewModel.uiState.value.placement,
            )
            assertEquals(
                listOf(
                    AnalyticsEventNames.EPISODE_MINI_PLAYER_MOVED to mapOf<String, Any>(
                        AnalyticsParams.CORNER to "bottom_start",
                        AnalyticsParams.IS_DOCKED to "true",
                    ),
                ),
                trackedEvents,
            )
        }

    @Test
    fun `GIVEN the video in the bottom end WHEN a drag lets it go back there THEN still tracks the move`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(session = genesisSession(status = EpisodePlaybackStatusModel.PLAYING))
            val drag = dragModel(
                centerX = 300f,
                centerY = 600f,
            )

            // When
            viewModel.onEvent(EpisodeMiniPlayerUiEvent.OnDragEnd(drag))

            // Then
            assertEquals(
                EpisodeMiniPlayerPlacement(
                    corner = EpisodeMiniPlayerCorner.BOTTOM_END,
                    isDocked = false,
                ),
                viewModel.uiState.value.placement,
            )
            assertEquals(
                listOf(
                    AnalyticsEventNames.EPISODE_MINI_PLAYER_MOVED to mapOf<String, Any>(
                        AnalyticsParams.CORNER to "bottom_end",
                        AnalyticsParams.IS_DOCKED to "false",
                    ),
                ),
                trackedEvents,
            )
        }

    @Test
    fun `GIVEN a docked video WHEN tapping its tab THEN brings it back to its corner and tracks it`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(session = genesisSession(status = EpisodePlaybackStatusModel.PLAYING))
            viewModel.onEvent(EpisodeMiniPlayerUiEvent.OnDragEnd(leftDockDrag()))
            trackedEvents.clear()

            // When
            viewModel.onEvent(EpisodeMiniPlayerUiEvent.OnDockedTabClick)

            // Then
            assertEquals(
                EpisodeMiniPlayerPlacement(
                    corner = EpisodeMiniPlayerCorner.BOTTOM_START,
                    isDocked = false,
                ),
                viewModel.uiState.value.placement,
            )
            assertEquals(
                listOf(AnalyticsEventNames.EPISODE_MINI_PLAYER_UNDOCKED to emptyMap<String, Any>()),
                trackedEvents,
            )
        }

    @Test
    fun `GIVEN a docked video WHEN the episode stops THEN keeps it docked while it leaves`() = viewModelStore.runTest {
        // Given
        prepareScenario(session = genesisSession(status = EpisodePlaybackStatusModel.PLAYING))
        viewModel.onEvent(EpisodeMiniPlayerUiEvent.OnDragEnd(leftDockDrag()))

        // When
        controller.setSession(null)

        // Then
        assertEquals(
            EpisodeMiniPlayerPlacement(
                corner = EpisodeMiniPlayerCorner.BOTTOM_START,
                isDocked = true,
            ),
            viewModel.uiState.value.placement,
        )
    }

    @Test
    fun `GIVEN a docked video WHEN the watch page shows THEN keeps it docked while it leaves`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(session = genesisSession(status = EpisodePlaybackStatusModel.PLAYING))
            viewModel.onEvent(EpisodeMiniPlayerUiEvent.OnDragEnd(leftDockDrag()))

            // When
            shownEpisodePlayers.show()

            // Then
            assertEquals(
                EpisodeMiniPlayerPlacement(
                    corner = EpisodeMiniPlayerCorner.BOTTOM_START,
                    isDocked = true,
                ),
                viewModel.uiState.value.placement,
            )
        }

    @Test
    fun `GIVEN a docked video WHEN a chapter takes the audio THEN keeps it docked while it leaves`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(session = genesisSession(status = EpisodePlaybackStatusModel.PLAYING))
            viewModel.onEvent(EpisodeMiniPlayerUiEvent.OnDragEnd(leftDockDrag()))

            // When
            activeOwner.value = ListeningAudioOwner.CHAPTER

            // Then
            assertEquals(
                EpisodeMiniPlayerPlacement(
                    corner = EpisodeMiniPlayerCorner.BOTTOM_START,
                    isDocked = true,
                ),
                viewModel.uiState.value.placement,
            )
        }

    @Test
    fun `GIVEN a docked video hidden by the watch page WHEN the mini player shows again THEN shows it undocked`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(session = genesisSession(status = EpisodePlaybackStatusModel.PLAYING))
            viewModel.onEvent(EpisodeMiniPlayerUiEvent.OnDragEnd(leftDockDrag()))
            shownEpisodePlayers.show()

            // When
            shownEpisodePlayers.hide()

            // Then
            assertEquals(
                1,
                viewModel.uiState.value.player
                    ?.episodeNumber,
            )
            assertEquals(
                EpisodeMiniPlayerPlacement(
                    corner = EpisodeMiniPlayerCorner.BOTTOM_START,
                    isDocked = false,
                ),
                viewModel.uiState.value.placement,
            )
        }

    @Test
    fun `GIVEN the video moved to the top start WHEN the episode stops and another starts THEN keeps the corner`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(session = genesisSession(status = EpisodePlaybackStatusModel.PLAYING))
            viewModel.onEvent(EpisodeMiniPlayerUiEvent.OnDragEnd(topStartDrag()))
            controller.setSession(null)

            // When
            controller.setSession(genesisSession(status = EpisodePlaybackStatusModel.PLAYING))

            // Then
            assertEquals(
                1,
                viewModel.uiState.value.player
                    ?.episodeNumber,
            )
            assertEquals(
                EpisodeMiniPlayerPlacement(
                    corner = EpisodeMiniPlayerCorner.TOP_START,
                    isDocked = false,
                ),
                viewModel.uiState.value.placement,
            )
        }

    private fun topStartDrag(): EpisodeMiniPlayerDragModel = dragModel(
        centerX = 100f,
        centerY = 200f,
    )

    private fun leftDockDrag(): EpisodeMiniPlayerDragModel = dragModel(
        centerX = 60f,
        centerY = 600f,
        velocityX = -1_000f,
    )

    private fun dragModel(
        centerX: Float,
        centerY: Float,
        velocityX: Float = 0f,
    ): EpisodeMiniPlayerDragModel = EpisodeMiniPlayerDragModel(
        centerX = centerX,
        centerY = centerY,
        velocityX = velocityX,
        velocityY = 0f,
        areaWidth = 400f,
        areaHeight = 800f,
        videoWidth = 120f,
        isRightToLeft = false,
    )

    private fun genesisSession(status: EpisodePlaybackStatusModel): EpisodePlaybackSessionModel = session(
        bookId = BookId.GEN,
        episode = 1,
        status = status,
        position = (ENGLISH_DURATION_SECONDS / 4).seconds,
        media = media(timeline(lines = emptyList()).copy(scenes = listOf(firstScene, secondScene))),
    )

    private fun TestScope.prepareScenario(
        session: EpisodePlaybackSessionModel?,
        isPlayerScreenAvailable: Boolean = true,
        openRoutes: List<EpisodePlayerNavRoute> = emptyList(),
        isForeground: Boolean = false,
    ) {
        appBackStack = AppBackStack()
        openRoutes.forEach { route -> appBackStack.execute(NavigationCommand.Navigate(route)) }
        controller = FakeEpisodePlaybackController()
        controller.setSession(session)
        controller.currentPosition = session?.position ?: Duration.ZERO
        shownEpisodePlayers = ShownEpisodePlayers()
        stageChoices = EpisodeStageChoices()
        activeOwner = MutableStateFlow(ListeningAudioOwner.EPISODE)
        commands = mutableListOf()
        appForegroundStateHolder = AppForegroundStateHolder()
        if (isForeground) appForegroundStateHolder.onForegrounded()
        trackedEvents = mutableListOf()
        val navigator = Navigator()
        backgroundScope.launch { navigator.commands.collect { command -> commands += command } }
        viewModel = viewModelStore.create(EpisodeMiniPlayerViewModel::class) {
            EpisodeMiniPlayerViewModel(
                playbackController = controller,
                navigator = navigator,
                appBackStack = appBackStack,
                isPlayerScreenAvailable = { isPlayerScreenAvailable },
                placementResolver = EpisodeMiniPlayerPlacementResolver(),
                shownEpisodePlayers = shownEpisodePlayers,
                stageChoices = stageChoices,
                uiModelMapper = EpisodeMiniPlayerUiModelMapper(TimelineResolver()),
                observeActiveListeningOwner = { activeOwner },
                appForegroundStateHolder = appForegroundStateHolder,
                trackEvent = TrackEvent { name, params -> trackedEvents += name to params },
            )
        }
    }
}
