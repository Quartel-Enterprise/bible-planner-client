package com.quare.bibleplanner.feature.read.presentation.listening.miniplayer

import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.quare.bibleplanner.core.chapterlistening.domain.audio.ListeningAudioOwner
import com.quare.bibleplanner.core.chapterlistening.domain.model.ChapterListeningAccessModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.ChapterListeningEventModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.ListeningSessionModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.ListeningStatusModel
import com.quare.bibleplanner.core.chapterlistening.domain.usecase.GetListeningTimeUseCase
import com.quare.bibleplanner.core.model.NavigationCommand
import com.quare.bibleplanner.core.model.Navigator
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.model.book.ChapterLocationModel
import com.quare.bibleplanner.core.model.loginwarning.LoginWarningReason
import com.quare.bibleplanner.core.model.route.ChapterListeningPlayerNavRoute
import com.quare.bibleplanner.core.model.route.LoginNavRoute
import com.quare.bibleplanner.core.model.route.LoginWarningNavRoute
import com.quare.bibleplanner.core.provider.analytics.domain.usecase.TrackEvent
import com.quare.bibleplanner.core.studyunlock.domain.store.StudyUnlockResultStore
import com.quare.bibleplanner.feature.read.fake.FakeChapterListeningController
import com.quare.bibleplanner.feature.read.fixture.listeningSession
import com.quare.bibleplanner.feature.read.presentation.listening.ChapterListeningGate
import com.quare.bibleplanner.feature.read.presentation.listening.ListeningPlaybackActions
import com.quare.bibleplanner.feature.read.presentation.listening.ShownReaders
import com.quare.bibleplanner.feature.read.presentation.listening.mapper.ListeningPlayerUiModelMapper
import com.quare.bibleplanner.feature.read.presentation.listening.model.ReadListeningUiEvent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
internal class ListeningMiniPlayerViewModelTest {
    private val testDispatcher = UnconfinedTestDispatcher()
    private val genesisOne = ChapterLocationModel(
        bookId = BookId.GEN,
        chapterNumber = 1,
    )
    private val genesisTwo = ChapterLocationModel(
        bookId = BookId.GEN,
        chapterNumber = 2,
    )
    private val playerUiModelMapper = ListeningPlayerUiModelMapper(GetListeningTimeUseCase())

    private lateinit var viewModel: ListeningMiniPlayerViewModel
    private lateinit var controller: FakeChapterListeningController
    private lateinit var shownReaders: ShownReaders
    private lateinit var isListeningEnabled: MutableStateFlow<Boolean>
    private lateinit var activeOwner: MutableStateFlow<ListeningAudioOwner?>
    private lateinit var commands: MutableList<NavigationCommand>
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
    fun `GIVEN a chapter playing WHEN observing THEN shows the player of the session at the current speed`() =
        runTest(testDispatcher) {
            // Given
            val session = listeningSession(chapter = genesisOne)
            prepareScenario(session = session)

            // When
            val player = viewModel.uiState.value.player

            // Then
            assertEquals(
                playerUiModelMapper.map(
                    session = session,
                    speed = 1f,
                ),
                player,
            )
        }

    @Test
    fun `GIVEN nothing playing WHEN observing THEN hides the player`() = runTest(testDispatcher) {
        // Given
        prepareScenario(session = null)

        // When
        val player = viewModel.uiState.value.player

        // Then
        assertNull(player)
    }

    @Test
    fun `GIVEN a chapter playing and listening turned off WHEN observing THEN hides the player`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(
                session = listeningSession(chapter = genesisOne),
                isEnabled = false,
            )

            // When
            val player = viewModel.uiState.value.player

            // Then
            assertNull(player)
        }

    @Test
    fun `GIVEN nothing playing WHEN a session starts later THEN shows the player`() = runTest(testDispatcher) {
        // Given
        prepareScenario(session = null)
        val session = listeningSession(chapter = genesisTwo)

        // When
        controller.setSession(session)

        // Then
        assertEquals(
            playerUiModelMapper.map(
                session = session,
                speed = 1f,
            ),
            viewModel.uiState.value.player,
        )
    }

    @Test
    fun `GIVEN a chapter playing WHEN the session stops THEN hides the player`() = runTest(testDispatcher) {
        // Given
        prepareScenario(session = listeningSession(chapter = genesisOne))

        // When
        controller.setSession(null)

        // Then
        assertNull(viewModel.uiState.value.player)
    }

    @Test
    fun `GIVEN a chapter playing WHEN listening is turned off THEN hides the player`() = runTest(testDispatcher) {
        // Given
        prepareScenario(session = listeningSession(chapter = genesisOne))

        // When
        isListeningEnabled.value = false

        // Then
        assertNull(viewModel.uiState.value.player)
    }

    @Test
    fun `GIVEN a chapter playing and listening off from the start WHEN the state arrives THEN keeps playing`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(
                session = listeningSession(chapter = genesisOne),
                isEnabled = false,
            )

            // When
            val calls = controller.calls

            // Then
            assertFalse("stop" in calls)
        }

    @Test
    fun `GIVEN a chapter playing WHEN listening is turned off THEN stops it`() = runTest(testDispatcher) {
        // Given
        prepareScenario(session = listeningSession(chapter = genesisOne))

        // When
        isListeningEnabled.value = false

        // Then
        assertTrue("stop" in controller.calls)
    }

    @Test
    fun `GIVEN a chapter playing WHEN the sleep timer ends THEN tells the root to show it`() = runTest(testDispatcher) {
        // Given
        prepareScenario(session = listeningSession(chapter = genesisOne))
        val actions = mutableListOf<ListeningMiniPlayerUiAction>()
        backgroundScope.launch { viewModel.uiAction.collect(actions::add) }

        // When
        controller.events.emit(ChapterListeningEventModel.SleepTimerEnded)

        // Then
        assertEquals(listOf<ListeningMiniPlayerUiAction>(ListeningMiniPlayerUiAction.ShowSleepTimerEnded), actions)
    }

    @Test
    fun `GIVEN a reader shown WHEN the sleep timer ends THEN leaves the message to the reader`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(session = listeningSession(chapter = genesisOne))
            shownReaders.show()
            val actions = mutableListOf<ListeningMiniPlayerUiAction>()
            backgroundScope.launch { viewModel.uiAction.collect(actions::add) }

            // When
            controller.events.emit(ChapterListeningEventModel.SleepTimerEnded)

            // Then
            assertTrue(actions.isEmpty())
        }

    @Test
    fun `GIVEN the reader hidden again WHEN the sleep timer ends THEN tells the root to show it`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(session = listeningSession(chapter = genesisOne))
            shownReaders.show()
            shownReaders.hide()
            val actions = mutableListOf<ListeningMiniPlayerUiAction>()
            backgroundScope.launch { viewModel.uiAction.collect(actions::add) }

            // When
            controller.events.emit(ChapterListeningEventModel.SleepTimerEnded)

            // Then
            assertEquals(listOf<ListeningMiniPlayerUiAction>(ListeningMiniPlayerUiAction.ShowSleepTimerEnded), actions)
        }

    @Test
    fun `GIVEN a chapter playing WHEN a reader shows THEN hides the player`() = runTest(testDispatcher) {
        // Given
        prepareScenario(session = listeningSession(chapter = genesisOne))

        // When
        shownReaders.show()

        // Then
        assertNull(viewModel.uiState.value.player)
    }

    @Test
    fun `GIVEN a chapter playing WHEN an episode takes the audio THEN hides the player`() = runTest(testDispatcher) {
        // Given
        prepareScenario(session = listeningSession(chapter = genesisOne))

        // When
        activeOwner.value = ListeningAudioOwner.EPISODE

        // Then
        assertNull(viewModel.uiState.value.player)
    }

    @Test
    fun `GIVEN a reader shown WHEN a session starts THEN keeps the player hidden`() = runTest(testDispatcher) {
        // Given
        prepareScenario(session = null)
        shownReaders.show()

        // When
        controller.setSession(listeningSession(chapter = genesisTwo))

        // Then
        assertNull(viewModel.uiState.value.player)
    }

    @Test
    fun `GIVEN a chapter playing under a shown reader WHEN the reader hides THEN shows the player again`() =
        runTest(testDispatcher) {
            // Given
            val session = listeningSession(chapter = genesisOne)
            prepareScenario(session = session)
            shownReaders.show()

            // When
            shownReaders.hide()

            // Then
            assertEquals(
                playerUiModelMapper.map(
                    session = session,
                    speed = 1f,
                ),
                viewModel.uiState.value.player,
            )
        }

    @Test
    fun `GIVEN a chapter playing under two shown readers WHEN one hides THEN keeps the player hidden`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(session = listeningSession(chapter = genesisOne))
            shownReaders.show()
            shownReaders.show()

            // When
            shownReaders.hide()

            // Then
            assertNull(viewModel.uiState.value.player)
        }

    @Test
    fun `GIVEN listening turned off under a shown reader WHEN the reader hides THEN keeps the player hidden`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(
                session = listeningSession(chapter = genesisOne),
                isEnabled = false,
            )
            shownReaders.show()

            // When
            shownReaders.hide()

            // Then
            assertNull(viewModel.uiState.value.player)
        }

    @Test
    fun `GIVEN a chapter playing WHEN the speed changes THEN maps the player at the new speed`() =
        runTest(testDispatcher) {
            // Given
            val session = listeningSession(chapter = genesisOne)
            prepareScenario(session = session)

            // When
            controller.state.update { it.copy(settings = it.settings.copy(speed = 2f)) }

            // Then
            assertEquals(
                playerUiModelMapper.map(
                    session = session,
                    speed = 2f,
                ),
                viewModel.uiState.value.player,
            )
        }

    @Test
    fun `GIVEN the next chapter locked WHEN observing THEN still shows the player with the locked chapter`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(
                session = listeningSession(
                    chapter = genesisOne,
                    status = ListeningStatusModel.NEXT_LOCKED,
                    lockedChapter = genesisTwo,
                ),
            )

            // When
            val player = viewModel.uiState.value.player

            // Then
            assertEquals(genesisTwo, player?.lockedChapter)
            assertEquals(ListeningStatusModel.NEXT_LOCKED, player?.status)
        }

    @Test
    fun `GIVEN a session that needs sign in WHEN observing THEN still shows the player`() = runTest(testDispatcher) {
        // Given
        prepareScenario(
            session = listeningSession(
                chapter = genesisOne,
                status = ListeningStatusModel.NEEDS_SIGN_IN,
            ),
        )

        // When
        val player = viewModel.uiState.value.player

        // Then
        assertEquals(ListeningStatusModel.NEEDS_SIGN_IN, player?.status)
    }

    @Test
    fun `GIVEN a chapter playing WHEN tapping the mini player THEN opens the full player and tracks it`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(session = listeningSession(chapter = genesisOne))

            // When
            viewModel.onEvent(ReadListeningUiEvent.OnMiniPlayerClick)

            // Then
            assertEquals(
                listOf<NavigationCommand>(NavigationCommand.Navigate(ChapterListeningPlayerNavRoute)),
                commands,
            )
            assertTrue(controller.calls.isEmpty())
            assertEquals(
                listOf<Pair<String, Map<String, Any>>>(
                    "chapter_listening_player_opened" to mapOf("source" to "mini_player"),
                ),
                trackedEvents,
            )
        }

    @Test
    fun `GIVEN a chapter playing WHEN tapping play pause THEN pauses it from the mini player`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(session = listeningSession(chapter = genesisOne))

            // When
            viewModel.onEvent(ReadListeningUiEvent.OnPlayPauseClick)

            // Then
            assertEquals(listOf("togglePlayPause"), controller.calls)
            assertEquals(
                listOf<Pair<String, Map<String, Any>>>(
                    "chapter_listening_control_clicked" to mapOf("control" to "pause", "surface" to "mini_player"),
                ),
                trackedEvents,
            )
        }

    @Test
    fun `GIVEN an interrupted chapter WHEN tapping play pause THEN resumes it from the mini player`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(
                session = listeningSession(
                    chapter = genesisOne,
                    status = ListeningStatusModel.INTERRUPTED,
                ),
            )

            // When
            viewModel.onEvent(ReadListeningUiEvent.OnPlayPauseClick)

            // Then
            assertEquals(listOf("togglePlayPause"), controller.calls)
            assertEquals(
                listOf<Pair<String, Map<String, Any>>>(
                    "chapter_listening_control_clicked" to mapOf("control" to "resume", "surface" to "mini_player"),
                ),
                trackedEvents,
            )
        }

    @Test
    fun `GIVEN a paused chapter WHEN tapping play pause THEN plays it from the mini player`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(
                session = listeningSession(
                    chapter = genesisOne,
                    status = ListeningStatusModel.PAUSED,
                ),
            )

            // When
            viewModel.onEvent(ReadListeningUiEvent.OnPlayPauseClick)

            // Then
            assertEquals(listOf("togglePlayPause"), controller.calls)
            assertEquals(
                listOf<Pair<String, Map<String, Any>>>(
                    "chapter_listening_control_clicked" to mapOf("control" to "play", "surface" to "mini_player"),
                ),
                trackedEvents,
            )
        }

    @Test
    fun `GIVEN nothing playing WHEN tapping play pause THEN does nothing and tracks nothing`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(session = null)

            // When
            viewModel.onEvent(ReadListeningUiEvent.OnPlayPauseClick)

            // Then
            assertTrue(controller.calls.isEmpty())
            assertTrue(trackedEvents.isEmpty())
        }

    @Test
    fun `GIVEN a chapter playing WHEN tapping next verse THEN moves to the next verse and tracks it`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(session = listeningSession(chapter = genesisOne))

            // When
            viewModel.onEvent(ReadListeningUiEvent.OnNextVerseClick)

            // Then
            assertEquals(listOf("nextVerse"), controller.calls)
            assertEquals(
                listOf<Pair<String, Map<String, Any>>>(
                    "chapter_listening_control_clicked" to
                        mapOf("control" to "next_verse", "surface" to "mini_player"),
                ),
                trackedEvents,
            )
        }

    @Test
    fun `GIVEN a chapter playing WHEN closing the mini player THEN stops listening and hides it`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(session = listeningSession(chapter = genesisOne))

            // When
            viewModel.onEvent(ReadListeningUiEvent.OnCloseClick)

            // Then
            assertEquals(listOf("stop"), controller.calls)
            assertNull(viewModel.uiState.value.player)
            assertEquals(
                listOf<Pair<String, Map<String, Any>>>(
                    "chapter_listening_stopped" to mapOf("surface" to "mini_player"),
                ),
                trackedEvents,
            )
        }

    @Test
    fun `GIVEN an expired session while logged out WHEN tapping the unavailable action THEN opens the login`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(
                session = listeningSession(
                    chapter = genesisOne,
                    status = ListeningStatusModel.NEEDS_SIGN_IN,
                ),
                authenticatedUserId = null,
            )

            // When
            viewModel.onEvent(ReadListeningUiEvent.OnUnavailableActionClick)

            // Then
            assertEquals(
                listOf<NavigationCommand>(NavigationCommand.Navigate(LoginNavRoute(notifyResultViaSnackbar = true))),
                commands,
            )
            assertTrue(controller.calls.isEmpty())
            assertEquals(
                listOf<Pair<String, Map<String, Any>>>(
                    "chapter_listening_sign_in_clicked" to mapOf("surface" to "mini_player"),
                ),
                trackedEvents,
            )
        }

    @Test
    fun `GIVEN a refused session while still signed in WHEN tapping the unavailable action THEN retries it`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(
                session = listeningSession(
                    chapter = genesisOne,
                    status = ListeningStatusModel.NEEDS_SIGN_IN,
                ),
                authenticatedUserId = "user-1",
            )

            // When
            viewModel.onEvent(ReadListeningUiEvent.OnUnavailableActionClick)

            // Then
            assertEquals(listOf("togglePlayPause"), controller.calls)
            assertTrue(commands.isEmpty())
            assertFalse(trackedEvents.any { (name, _) -> name == "chapter_listening_sign_in_clicked" })
        }

    @Test
    fun `GIVEN a chapter that needs a connection WHEN tapping the unavailable action THEN retries it`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(
                session = listeningSession(
                    chapter = genesisOne,
                    status = ListeningStatusModel.NEEDS_CONNECTION,
                ),
            )

            // When
            viewModel.onEvent(ReadListeningUiEvent.OnUnavailableActionClick)

            // Then
            assertEquals(listOf("togglePlayPause"), controller.calls)
            assertTrue(commands.isEmpty())
            assertEquals(
                listOf<Pair<String, Map<String, Any>>>(
                    "chapter_listening_control_clicked" to mapOf("control" to "retry", "surface" to "mini_player"),
                ),
                trackedEvents,
            )
        }

    @Test
    fun `GIVEN nothing playing WHEN tapping the unavailable action THEN does nothing`() = runTest(testDispatcher) {
        // Given
        prepareScenario(session = null)

        // When
        viewModel.onEvent(ReadListeningUiEvent.OnUnavailableActionClick)

        // Then
        assertTrue(controller.calls.isEmpty())
        assertTrue(commands.isEmpty())
        assertTrue(trackedEvents.isEmpty())
    }

    @Test
    fun `GIVEN the next chapter locked WHEN unlocking it THEN continues into it from the mini player`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(
                session = listeningSession(
                    chapter = genesisOne,
                    status = ListeningStatusModel.NEXT_LOCKED,
                    lockedChapter = genesisTwo,
                ),
            )

            // When
            viewModel.onEvent(ReadListeningUiEvent.OnUnlockNextClick)

            // Then
            assertEquals(listOf("continueLockedChapter"), controller.calls)
            assertEquals(
                listOf<Pair<String, Map<String, Any>>>(
                    "chapter_listening_unlock_clicked" to mapOf("surface" to "mini_player"),
                ),
                trackedEvents,
            )
        }

    @Test
    fun `GIVEN the next chapter locked while logged out WHEN unlocking it THEN asks to log in first`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(
                session = listeningSession(
                    chapter = genesisOne,
                    status = ListeningStatusModel.NEXT_LOCKED,
                    lockedChapter = genesisTwo,
                ),
                access = ChapterListeningAccessModel.LoginRequired,
            )

            // When
            viewModel.onEvent(ReadListeningUiEvent.OnUnlockNextClick)

            // Then
            assertTrue(controller.calls.isEmpty())
            assertEquals(
                listOf<NavigationCommand>(
                    NavigationCommand.Navigate(LoginWarningNavRoute(LoginWarningReason.ChapterListening.key)),
                ),
                commands,
            )
        }

    @Test
    fun `GIVEN a chapter playing with no chapter locked WHEN unlocking THEN does nothing`() = runTest(testDispatcher) {
        // Given
        prepareScenario(session = listeningSession(chapter = genesisOne))

        // When
        viewModel.onEvent(ReadListeningUiEvent.OnUnlockNextClick)

        // Then
        assertTrue(controller.calls.isEmpty())
        assertTrue(commands.isEmpty())
        assertTrue(trackedEvents.isEmpty())
    }

    private fun TestScope.prepareScenario(
        session: ListeningSessionModel?,
        isEnabled: Boolean = true,
        authenticatedUserId: String? = null,
        access: ChapterListeningAccessModel = ChapterListeningAccessModel.Open,
    ) {
        controller = FakeChapterListeningController(session = session)
        shownReaders = ShownReaders()
        isListeningEnabled = MutableStateFlow(isEnabled)
        activeOwner = MutableStateFlow(ListeningAudioOwner.CHAPTER)
        commands = mutableListOf()
        trackedEvents = mutableListOf()
        val navigator = Navigator()
        backgroundScope.launch { navigator.commands.collect { command -> commands += command } }
        val trackEvent = TrackEvent { name, params -> trackedEvents += name to params }
        val gate = ChapterListeningGate(
            getChapterListeningAccess = { access },
            recordChapterListeningUnlock = { _, _ -> },
            unlockFreeChapterListening = { },
            prepareRewardedUnlockOffer = { false },
            checkRewardedUnlockEnabled = { true },
            studyUnlockResultStore = StudyUnlockResultStore(),
            navigator = navigator,
        )
        viewModel = ViewModelProvider.create(
            store = ViewModelStore(),
            factory = viewModelFactory {
                initializer {
                    ListeningMiniPlayerViewModel(
                        controller = controller,
                        playbackActions = ListeningPlaybackActions(
                            controller = controller,
                            gate = gate,
                            navigator = navigator,
                            trackEvent = trackEvent,
                            getAuthenticatedUserId = { authenticatedUserId },
                        ),
                        navigator = navigator,
                        shownReaders = shownReaders,
                        playerUiModelMapper = playerUiModelMapper,
                        observeIsChapterListeningEnabled = { isListeningEnabled },
                        observeActiveListeningOwner = { activeOwner },
                        trackEvent = trackEvent,
                    )
                }
            },
        )[ListeningMiniPlayerViewModel::class]
    }
}
