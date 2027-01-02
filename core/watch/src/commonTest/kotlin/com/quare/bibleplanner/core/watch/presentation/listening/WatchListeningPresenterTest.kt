package com.quare.bibleplanner.core.watch.presentation.listening

import com.quare.bibleplanner.core.books.testing.FakeBooksRepository
import com.quare.bibleplanner.core.chapterlistening.domain.model.ChapterDirectionModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.ChapterListeningBlockReason
import com.quare.bibleplanner.core.chapterlistening.domain.model.ChapterListeningPermissionModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.ListeningDayModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.ListeningSegmentModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.ListeningSessionModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.ListeningSleepTimerModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.ListeningSleepTimerOption
import com.quare.bibleplanner.core.chapterlistening.domain.model.ListeningStatusModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.selectedOption
import com.quare.bibleplanner.core.chapterlistening.domain.usecase.GetListeningTimeUseCase
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.model.book.ChapterLocationModel
import com.quare.bibleplanner.core.model.plan.PlanDayLocationModel
import com.quare.bibleplanner.core.plan.data.mapper.ChaptersRangeMapper
import com.quare.bibleplanner.core.plan.testing.chaptersPassage
import com.quare.bibleplanner.core.plan.testing.planDay
import com.quare.bibleplanner.core.plan.testing.week
import com.quare.bibleplanner.core.todayreading.domain.model.SelectedPlanModel
import com.quare.bibleplanner.core.watch.domain.model.OpenOnPhoneResult
import com.quare.bibleplanner.core.watch.domain.model.PhoneDestination
import com.quare.bibleplanner.core.watch.domain.model.WatchListeningOriginModel
import com.quare.bibleplanner.core.watch.domain.usecase.IsWatchListeningActiveUseCase
import com.quare.bibleplanner.core.watch.domain.usecase.WatchListeningOriginHolder
import com.quare.bibleplanner.core.watch.fake.FakeWatchAudioOutput
import com.quare.bibleplanner.core.watch.fake.FakeWatchListeningController
import com.quare.bibleplanner.core.watch.fake.FakeWatchProStatusRepository
import com.quare.bibleplanner.core.watch.fake.MarkRequest
import com.quare.bibleplanner.core.watch.fake.UnansweredDeviceAudioOutput
import com.quare.bibleplanner.core.watch.fake.chapterLocation
import com.quare.bibleplanner.core.watch.fake.dayLocation
import com.quare.bibleplanner.core.watch.fake.genesisVerses
import com.quare.bibleplanner.core.watch.fake.headphones
import com.quare.bibleplanner.core.watch.fake.listeningSession
import com.quare.bibleplanner.core.watch.fake.storedBook
import com.quare.bibleplanner.core.watch.fake.watchPlan
import com.quare.bibleplanner.core.watch.fake.watchSpeaker
import com.quare.bibleplanner.core.watch.fake.wholeBookPassage
import com.quare.bibleplanner.core.watch.fake.wholeChapterSegment
import com.quare.bibleplanner.core.watch.presentation.day.WatchDayPassageModel
import com.quare.bibleplanner.core.watch.presentation.day.WatchDayPassagesMapper
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** The day is read as Genesis 1, Genesis 2 and the whole book of Jonah, with four chapters: three rows, in this order. */
@OptIn(ExperimentalCoroutinesApi::class)
internal class WatchListeningPresenterTest {
    private val day = dayLocation(
        weekNumber = 1,
        dayNumber = 1,
    )
    private val otherDay = dayLocation(
        weekNumber = 1,
        dayNumber = 2,
    )
    private val genesis1 = chapterLocation(
        bookId = BookId.GEN,
        chapterNumber = 1,
    )
    private val genesis2 = chapterLocation(
        bookId = BookId.GEN,
        chapterNumber = 2,
    )
    private val dayReading = ListeningDayModel(
        location = day,
        segments = listOf(
            genesis1,
            genesis2,
            jonah(1),
            jonah(2),
            jonah(3),
            jonah(4),
        ).map(::wholeChapterSegment),
    )

    private lateinit var planFlow: MutableStateFlow<SelectedPlanModel?>
    private lateinit var controller: FakeWatchListeningController
    private lateinit var audioOutput: FakeWatchAudioOutput
    private lateinit var watchProStatusRepository: FakeWatchProStatusRepository
    private lateinit var permission: ChapterListeningPermissionModel
    private lateinit var isServerAnswering: MutableStateFlow<Boolean>
    private lateinit var requestedChapters: MutableList<ChapterLocationModel>
    private lateinit var markRequests: MutableList<MarkRequest>
    private lateinit var openedDestinations: MutableList<PhoneDestination>
    private lateinit var trackedEvents: MutableList<Pair<String, Map<String, Any>>>
    private lateinit var originHolder: WatchListeningOriginHolder
    private lateinit var presenter: WatchListeningPresenter
    private lateinit var actions: List<WatchListeningUiAction>
    private lateinit var actionsJob: Job

    @Test
    fun `GIVEN a plan that did not load yet WHEN opening the player THEN shows it loading`() = runTest {
        // Given
        prepareScenario()
        planFlow.value = null

        // When
        runCurrent()

        // Then
        assertEquals(WatchListeningUiState.Loading, presenter.uiState.value)
        assertTrue(actions.isEmpty())
    }

    @Test
    fun `GIVEN an unread day WHEN opening from today THEN plays its reading from the first chapter`() = runTest {
        // Given
        prepareScenario()

        // When
        runCurrent()

        // Then
        assertEquals(listOf(dayReading to genesis1), controller.startedDayReadings)
        assertEquals(listOf(genesis1), requestedChapters)
        assertEquals("GEN 1", assertIs<WatchListeningUiState.Player>(presenter.uiState.value).title)
    }

    @Test
    fun `GIVEN the first chapter read WHEN opening from today THEN plays from the first one still unread`() = runTest {
        // Given
        prepareScenario(readChapters = setOf(1))

        // When
        runCurrent()

        // Then
        assertEquals(
            listOf(dayReading.copy(segments = dayReading.segments.drop(1)) to genesis2),
            controller.startedDayReadings,
        )
        assertEquals(listOf(genesis2), requestedChapters)
    }

    @Test
    fun `GIVEN a day all read WHEN opening from today THEN plays from its first chapter`() = runTest {
        // Given
        prepareScenario(
            readChapters = setOf(1, 2),
            isJonahRead = true,
        )

        // When
        runCurrent()

        // Then
        assertEquals(listOf(dayReading to genesis1), controller.startedDayReadings)
    }

    @Test
    fun `GIVEN a chapter in the reader WHEN opening the player from it THEN plays only that chapter`() = runTest {
        // Given
        prepareScenario(rowIndex = 1)

        // When
        runCurrent()

        // Then
        assertEquals(listOf(wholeChapterSegment(genesis2)), controller.startedSegments)
        assertEquals(listOf(genesis2), requestedChapters)
        assertTrue(controller.startedDayReadings.isEmpty())
    }

    @Test
    fun `GIVEN a chapter split between two days WHEN opening it from the reader THEN plays only its verses`() =
        runTest {
            // Given
            prepareScenario(rowIndex = 0)
            planFlow.value = watchPlan(
                weeks = listOf(
                    week(
                        number = 1,
                        days = listOf(
                            planDay(
                                number = 1,
                                passages = listOf(
                                    genesisVerses(
                                        startVerse = 2,
                                        endVerse = 3,
                                    ),
                                ),
                            ),
                        ),
                    ),
                ),
                nextDay = day,
            )

            // When
            runCurrent()

            // Then
            assertEquals(
                listOf(
                    ListeningSegmentModel(
                        chapter = genesis1,
                        startVerse = 2,
                        endVerse = 3,
                    ),
                ),
                controller.startedSegments,
            )
            assertEquals(listOf(genesis1), requestedChapters)
        }

    @Test
    fun `GIVEN no output WHEN the player waits for one THEN follows the outputs of the watch only once`() = runTest {
        // Given
        prepareScenario(isOutputReady = false)

        // When
        runCurrent()

        // Then
        assertIs<WatchListeningUiState.NoOutput>(presenter.uiState.value)
        assertEquals(1, audioOutput.isReady.subscriptionCount.value)
    }

    @Test
    fun `GIVEN a day the plan does not have WHEN opening the player THEN closes without asking the server`() = runTest {
        // Given
        prepareScenario(openedDay = otherDay)

        // When
        runCurrent()

        // Then
        assertEquals(listOf<WatchListeningUiAction>(WatchListeningUiAction.Close), actions)
        assertTrue(requestedChapters.isEmpty())
    }

    @Test
    fun `GIVEN a row the day does not have WHEN opening the player THEN closes without asking the server`() = runTest {
        // Given
        prepareScenario(rowIndex = 3)

        // When
        runCurrent()

        // Then
        assertEquals(listOf<WatchListeningUiAction>(WatchListeningUiAction.Close), actions)
        assertTrue(requestedChapters.isEmpty())
    }

    @Test
    fun `GIVEN the day already playing WHEN opening it from today THEN only shows it`() = runTest {
        // Given
        // Without an output, so asking for one would show.
        prepareScenario(
            session = daySession(genesis2),
            isOutputReady = false,
        )

        // When
        runCurrent()

        // Then
        assertEquals("GEN 2", assertIs<WatchListeningUiState.Player>(presenter.uiState.value).title)
        assertNothingAsked()
    }

    @Test
    fun `GIVEN a chapter already playing WHEN opening it from the reader THEN only shows it`() = runTest {
        // Given
        prepareScenario(
            rowIndex = 1,
            session = daySession(genesis2),
            isOutputReady = false,
        )

        // When
        runCurrent()

        // Then
        assertEquals("GEN 2", assertIs<WatchListeningUiState.Player>(presenter.uiState.value).title)
        assertNothingAsked()
    }

    @Test
    fun `GIVEN another chapter playing WHEN opening one from the reader THEN plays the one opened`() = runTest {
        // Given
        prepareScenario(
            rowIndex = 1,
            session = daySession(genesis1),
        )

        // When
        runCurrent()

        // Then
        assertEquals(listOf(wholeChapterSegment(genesis2)), controller.startedSegments)
        assertEquals(listOf(genesis2), requestedChapters)
        assertTrue(actions.isEmpty())
    }

    @Test
    fun `GIVEN the next chapter locked WHEN opening the day again THEN asks for that chapter and plays from it`() =
        runTest {
            // Given
            prepareScenario(
                session = daySession(genesis1).copy(
                    status = ListeningStatusModel.NEXT_LOCKED,
                    lockedSegment = wholeChapterSegment(genesis2),
                ),
            )

            // When
            runCurrent()

            // Then
            assertEquals(listOf(genesis2), requestedChapters)
            assertEquals(listOf(dayReading to genesis2), controller.startedDayReadings)
        }

    @Test
    fun `GIVEN a locked chapter read elsewhere WHEN opening the day again THEN plays from the first unread`() =
        runTest {
            // Given
            prepareScenario(
                readChapters = setOf(1, 2),
                session = daySession(genesis1).copy(
                    status = ListeningStatusModel.NEXT_LOCKED,
                    lockedSegment = wholeChapterSegment(genesis2),
                ),
            )

            // When
            runCurrent()

            // Then
            assertEquals(listOf(jonah(1)), requestedChapters)
        }

    @Test
    fun `GIVEN any player WHEN it opens THEN renews what the watch knows about Pro`() = runTest {
        // Given
        prepareScenario()

        // When
        runCurrent()

        // Then
        assertEquals(1, watchProStatusRepository.fetchCount)
    }

    @Test
    fun `GIVEN another screen over the player WHEN it stops meanwhile THEN closes when that screen leaves`() = runTest {
        // Given
        prepareScenario()
        runCurrent()
        actionsJob.cancel()

        // When
        controller.setSession(null)
        runCurrent()
        val action = presenter.uiAction.first()

        // Then
        assertEquals(WatchListeningUiAction.Close, action)
    }

    @Test
    fun `GIVEN the day heard to the end WHEN opening it from today THEN plays it again`() = runTest {
        // Given
        prepareScenario(session = finishedDaySession())

        // When
        runCurrent()

        // Then
        assertEquals(listOf(dayReading to genesis1), controller.startedDayReadings)
        assertEquals(listOf(genesis1), requestedChapters)
    }

    @Test
    fun `GIVEN no audio output WHEN opening the player THEN asks for one before the server`() = runTest {
        // Given
        prepareScenario(isOutputReady = false)

        // When
        runCurrent()

        // Then
        assertEquals(WatchListeningUiState.NoOutput(isSpeakerOffered = true), presenter.uiState.value)
        assertNothingAsked()
    }

    @Test
    fun `GIVEN a watch without its speaker to offer WHEN there is no output THEN does not offer it`() = runTest {
        // Given
        prepareScenario(
            isOutputReady = false,
            isSpeakerOffered = false,
        )

        // When
        runCurrent()

        // Then
        assertEquals(WatchListeningUiState.NoOutput(isSpeakerOffered = false), presenter.uiState.value)
    }

    @Test
    fun `GIVEN a player waiting for an output WHEN headphones connect THEN asks the server and plays`() = runTest {
        // Given
        prepareScenario(isOutputReady = false)
        runCurrent()

        // When
        audioOutput.isReady.value = true
        runCurrent()

        // Then
        assertEquals(listOf(genesis1), requestedChapters)
        assertEquals(listOf(dayReading to genesis1), controller.startedDayReadings)
        assertIs<WatchListeningUiState.Player>(presenter.uiState.value)
    }

    @Test
    fun `GIVEN a paused chapter WHEN the output goes away and comes back THEN asks for one only meanwhile`() = runTest {
        // Given
        prepareScenario()
        runCurrent()
        controller.togglePlayPause()

        // When
        audioOutput.isReady.value = false
        runCurrent()
        val stateWithoutOutput = presenter.uiState.value
        audioOutput.isReady.value = true
        runCurrent()

        // Then
        assertEquals(WatchListeningUiState.NoOutput(isSpeakerOffered = true), stateWithoutOutput)
        assertIs<WatchListeningUiState.Player>(presenter.uiState.value)
        assertEquals(1, requestedChapters.size)
    }

    @Test
    fun `GIVEN a server that takes long WHEN asking to listen THEN plays nothing until it answers`() = runTest {
        // Given
        prepareScenario()
        isServerAnswering.value = false

        // When
        runCurrent()

        // Then
        assertEquals(WatchListeningUiState.Preparing("GEN 1"), presenter.uiState.value)
        assertTrue(controller.startedDayReadings.isEmpty())
    }

    @Test
    fun `GIVEN the free chapter already used WHEN opening the player THEN shows the limit and plays nothing`() =
        runTest {
            // Given
            prepareScenario(blockReason = ChapterListeningBlockReason.DAILY_LIMIT_REACHED)

            // When
            runCurrent()

            // Then
            assertEquals(WatchListeningUiState.LimitReached(isFreeChapterUsed = true), presenter.uiState.value)
            assertTrue(controller.startedDayReadings.isEmpty())
        }

    @Test
    fun `GIVEN a version that is not narrated WHEN opening the player THEN names the selected version`() = runTest {
        // Given
        prepareScenario(blockReason = ChapterListeningBlockReason.VERSION_NOT_ENABLED)

        // When
        runCurrent()

        // Then
        assertEquals(
            WatchListeningUiState.Unavailable(
                reason = WatchListeningUnavailableReason.VERSION_NOT_NARRATED,
                versionId = VERSION_ID,
            ),
            presenter.uiState.value,
        )
    }

    @Test
    fun `GIVEN a request the server blocked WHEN retrying THEN asks again and plays`() = runTest {
        // Given
        prepareScenario(blockReason = ChapterListeningBlockReason.NARRATION_SWITCHED_OFF)
        runCurrent()
        permission = ChapterListeningPermissionModel.Allowed

        // When
        presenter.onEvent(WatchListeningUiEvent.OnRetryClick)
        runCurrent()

        // Then
        assertEquals(listOf(genesis1, genesis1), requestedChapters)
        assertIs<WatchListeningUiState.Player>(presenter.uiState.value)
        assertEquals(listOf(controlEvent("retry")), trackedEvents)
    }

    @Test
    fun `GIVEN a request the server blocked WHEN retrying without an output THEN asks for the output first`() =
        runTest {
            // Given
            prepareScenario(blockReason = ChapterListeningBlockReason.NARRATION_SWITCHED_OFF)
            runCurrent()
            audioOutput.isReady.value = false

            // When
            presenter.onEvent(WatchListeningUiEvent.OnRetryClick)
            runCurrent()

            // Then
            assertEquals(WatchListeningUiState.NoOutput(isSpeakerOffered = true), presenter.uiState.value)
            assertEquals(1, requestedChapters.size)
        }

    @Test
    fun `GIVEN a player that lost the connection WHEN retrying THEN resumes it without asking again`() = runTest {
        // Given
        prepareScenario()
        runCurrent()
        controller.updateSession { session -> session.copy(status = ListeningStatusModel.NEEDS_CONNECTION) }
        runCurrent()

        // When
        presenter.onEvent(WatchListeningUiEvent.OnRetryClick)
        runCurrent()

        // Then
        assertEquals(1, controller.playPauseToggles)
        assertEquals(1, requestedChapters.size)
        assertEquals(1, controller.startedDayReadings.size)
    }

    @Test
    fun `GIVEN a chapter playing WHEN tapping play or pause twice THEN pauses and then resumes it`() = runTest {
        // Given
        prepareScenario()
        runCurrent()

        // When
        presenter.onEvent(WatchListeningUiEvent.OnPlayPauseClick)
        runCurrent()
        val isPlayingAfterFirstTap = assertIs<WatchListeningUiState.Player>(presenter.uiState.value).isPlaying
        presenter.onEvent(WatchListeningUiEvent.OnPlayPauseClick)
        runCurrent()

        // Then
        assertEquals(false, isPlayingAfterFirstTap)
        assertEquals(true, assertIs<WatchListeningUiState.Player>(presenter.uiState.value).isPlaying)
        assertEquals(listOf(controlEvent("pause"), controlEvent("resume")), trackedEvents)
    }

    @Test
    fun `GIVEN nothing playing yet WHEN tapping play or pause THEN does nothing`() = runTest {
        // Given
        prepareScenario(isOutputReady = false)
        runCurrent()

        // When
        presenter.onEvent(WatchListeningUiEvent.OnPlayPauseClick)

        // Then
        assertEquals(0, controller.playPauseToggles)
        assertTrue(trackedEvents.isEmpty())
    }

    @Test
    fun `GIVEN the normal speed WHEN tapping it for a whole round THEN goes through every speed`() = runTest {
        // Given
        prepareScenario()
        runCurrent()

        // When
        val speeds = List(6) {
            presenter.onEvent(WatchListeningUiEvent.OnSpeedClick)
            controller.state.value.settings.speed
        }

        // Then
        assertEquals(listOf(1.25f, 1.5f, 1.75f, 2f, 0.75f, 1f), speeds)
        assertEquals(
            listOf(1.25, 1.5, 1.75, 2.0, 0.75, 1.0).map { speed ->
                "chapter_listening_speed_changed" to mapOf<String, Any>("speed" to speed)
            },
            trackedEvents,
        )
    }

    @Test
    fun `GIVEN no sleep timer WHEN tapping it for a whole round THEN goes through every option`() = runTest {
        // Given
        prepareScenario()
        runCurrent()

        // When
        val options = List(4) {
            presenter.onEvent(WatchListeningUiEvent.OnSleepTimerClick)
            controller.state.value.sleepTimer.selectedOption
        }

        // Then
        assertEquals(
            listOf(
                ListeningSleepTimerOption.FIFTEEN_MINUTES,
                ListeningSleepTimerOption.THIRTY_MINUTES,
                ListeningSleepTimerOption.END_OF_CHAPTER,
                ListeningSleepTimerOption.OFF,
            ),
            options,
        )
        assertEquals(
            listOf("fifteen_minutes", "thirty_minutes", "end_of_chapter", "off").map { option ->
                "chapter_listening_sleep_timer_set" to mapOf<String, Any>("option" to option)
            },
            trackedEvents,
        )
        assertEquals(ListeningSleepTimerModel.Off, controller.state.value.sleepTimer)
    }

    @Test
    fun `GIVEN a chapter playing WHEN moving between verses THEN moves the player and tracks each tap`() = runTest {
        // Given
        prepareScenario()
        runCurrent()

        // When
        presenter.onEvent(WatchListeningUiEvent.OnNextVerseClick)
        presenter.onEvent(WatchListeningUiEvent.OnPreviousVerseClick)

        // Then
        assertEquals(1, controller.nextVerseCalls)
        assertEquals(1, controller.previousVerseCalls)
        assertEquals(listOf(controlEvent("next_verse"), controlEvent("previous_verse")), trackedEvents)
    }

    @Test
    fun `GIVEN a chapter playing WHEN tapping the next one THEN asks the server and plays it`() = runTest {
        // Given
        prepareScenario()
        runCurrent()
        controller.adjacentChapter = genesis2

        // When
        presenter.onEvent(WatchListeningUiEvent.OnNextChapterClick)
        runCurrent()

        // Then
        assertEquals(listOf(genesis1, genesis2), requestedChapters)
        assertEquals(listOf(moveToGenesis2(shouldPlay = true)), controller.chapterMoves)
        assertEquals(listOf(controlEvent("next_chapter")), trackedEvents)
    }

    @Test
    fun `GIVEN a server that takes long WHEN tapping the next chapter THEN stays on this one until it answers`() =
        runTest {
            // Given
            prepareScenario()
            runCurrent()
            controller.adjacentChapter = genesis2
            isServerAnswering.value = false

            // When
            presenter.onEvent(WatchListeningUiEvent.OnNextChapterClick)
            runCurrent()

            // Then
            assertTrue(controller.chapterMoves.isEmpty())
            assertEquals("GEN 1", assertIs<WatchListeningUiState.Player>(presenter.uiState.value).title)
        }

    @Test
    fun `GIVEN the free chapter playing WHEN tapping the next one THEN shows the limit and it goes on playing`() =
        runTest {
            // Given
            prepareScenario()
            runCurrent()
            controller.adjacentChapter = genesis2
            permission = ChapterListeningPermissionModel.Blocked(ChapterListeningBlockReason.DAILY_LIMIT_REACHED)
            val playingState = controller.state.value

            // When
            presenter.onEvent(WatchListeningUiEvent.OnNextChapterClick)
            runCurrent()

            // Then
            assertEquals(WatchListeningUiState.LimitReached(isFreeChapterUsed = true), presenter.uiState.value)
            assertTrue(controller.chapterMoves.isEmpty())
            assertEquals(true, playingState.session?.isPlaying)
            assertEquals(playingState, controller.state.value)
            assertTrue(actions.isEmpty())
        }

    @Test
    fun `GIVEN the next chapter refused WHEN the one still playing stops THEN closes the screen`() = runTest {
        // Given
        prepareScenario()
        runCurrent()
        controller.adjacentChapter = genesis2
        permission = ChapterListeningPermissionModel.Blocked(ChapterListeningBlockReason.DAILY_LIMIT_REACHED)
        presenter.onEvent(WatchListeningUiEvent.OnNextChapterClick)
        runCurrent()

        // When
        controller.setSession(null)
        runCurrent()

        // Then
        assertEquals(listOf<WatchListeningUiAction>(WatchListeningUiAction.Close), actions)
    }

    @Test
    fun `GIVEN the next chapter refused WHEN retrying THEN goes back to the one still playing`() = runTest {
        // Given
        prepareScenario()
        runCurrent()
        controller.adjacentChapter = genesis2
        permission = ChapterListeningPermissionModel.Blocked(ChapterListeningBlockReason.NARRATION_SWITCHED_OFF)
        presenter.onEvent(WatchListeningUiEvent.OnNextChapterClick)
        runCurrent()

        // When
        presenter.onEvent(WatchListeningUiEvent.OnRetryClick)
        runCurrent()

        // Then
        val player = assertIs<WatchListeningUiState.Player>(presenter.uiState.value)
        assertEquals("GEN 1", player.title)
        assertEquals(true, player.isPlaying)
        assertEquals(1, controller.startedDayReadings.size)
        assertEquals(0, controller.playPauseToggles)
    }

    @Test
    fun `GIVEN the next chapter refused WHEN the one still playing ends THEN offers to mark it`() = runTest {
        // Given
        prepareScenario()
        runCurrent()
        controller.adjacentChapter = genesis2
        permission = ChapterListeningPermissionModel.Blocked(ChapterListeningBlockReason.DAILY_LIMIT_REACHED)
        presenter.onEvent(WatchListeningUiEvent.OnNextChapterClick)
        runCurrent()

        // When
        controller.updateSession { session ->
            session.copy(
                status = ListeningStatusModel.NEXT_LOCKED,
                finishedChapter = genesis1,
            )
        }
        runCurrent()

        // Then
        assertEquals("GEN 1", assertIs<WatchListeningUiState.Finished>(presenter.uiState.value).title)
    }

    @Test
    fun `GIVEN the next chapter refused WHEN the reading goes on elsewhere THEN shows the chapter playing`() = runTest {
        // Given
        prepareScenario()
        runCurrent()
        controller.adjacentChapter = genesis2
        permission = ChapterListeningPermissionModel.Blocked(ChapterListeningBlockReason.DAILY_LIMIT_REACHED)
        presenter.onEvent(WatchListeningUiEvent.OnNextChapterClick)
        runCurrent()

        // When
        controller.setSession(daySession(genesis2))
        runCurrent()

        // Then
        assertEquals("GEN 2", assertIs<WatchListeningUiState.Player>(presenter.uiState.value).title)
    }

    @Test
    fun `GIVEN an old refusal WHEN another chapter loses the connection and retrying THEN resumes it`() = runTest {
        // Given
        prepareScenario()
        runCurrent()
        controller.adjacentChapter = genesis2
        permission = ChapterListeningPermissionModel.Blocked(ChapterListeningBlockReason.DAILY_LIMIT_REACHED)
        presenter.onEvent(WatchListeningUiEvent.OnNextChapterClick)
        runCurrent()
        controller.setSession(daySession(genesis2).copy(status = ListeningStatusModel.NEEDS_CONNECTION))
        runCurrent()

        // When
        presenter.onEvent(WatchListeningUiEvent.OnRetryClick)
        runCurrent()

        // Then
        assertEquals(1, controller.playPauseToggles)
    }

    @Test
    fun `GIVEN the server asked about the next chapter WHEN stopping before it answers THEN never moves to it`() =
        runTest {
            // Given
            prepareScenario()
            runCurrent()
            controller.adjacentChapter = genesis2
            isServerAnswering.value = false
            presenter.onEvent(WatchListeningUiEvent.OnNextChapterClick)
            runCurrent()

            // When
            presenter.onEvent(WatchListeningUiEvent.OnStopClick)
            runCurrent()
            isServerAnswering.value = true
            runCurrent()

            // Then
            assertTrue(controller.chapterMoves.isEmpty())
            assertEquals(listOf<WatchListeningUiAction>(WatchListeningUiAction.Close), actions)
        }

    @Test
    fun `GIVEN the server asked about the next chapter WHEN the headset stops the player THEN never moves to it`() =
        runTest {
            // Given
            prepareScenario()
            runCurrent()
            controller.adjacentChapter = genesis2
            isServerAnswering.value = false
            presenter.onEvent(WatchListeningUiEvent.OnNextChapterClick)
            runCurrent()

            // When
            controller.setSession(null)
            runCurrent()
            isServerAnswering.value = true
            runCurrent()

            // Then
            assertTrue(controller.chapterMoves.isEmpty())
        }

    @Test
    fun `GIVEN the reading of the day WHEN a chapter plays THEN names the one that next would play`() = runTest {
        // Given
        prepareScenario()
        controller.adjacentChapter = genesis2

        // When
        runCurrent()

        // Then
        assertEquals("GEN 2", assertIs<WatchListeningUiState.Player>(presenter.uiState.value).nextTitle)
    }

    @Test
    fun `GIVEN a chapter opened by itself WHEN it plays THEN there is no next one`() = runTest {
        // Given
        prepareScenario(rowIndex = 0)
        controller.adjacentChapter = genesis2

        // When
        runCurrent()

        // Then
        assertNull(assertIs<WatchListeningUiState.Player>(presenter.uiState.value).nextTitle)
    }

    @Test
    fun `GIVEN a system that never names the device WHEN a chapter plays THEN shows its player`() = runTest {
        // Given
        prepareScenario(isDeviceAnswered = false)

        // When
        runCurrent()

        // Then
        assertNull(assertIs<WatchListeningUiState.Player>(presenter.uiState.value).outputDevice)
    }

    @Test
    fun `GIVEN a paused chapter WHEN tapping the next one THEN asks the server and plays it`() = runTest {
        // Given
        prepareScenario()
        runCurrent()
        controller.adjacentChapter = genesis2
        controller.togglePlayPause()
        runCurrent()

        // When
        presenter.onEvent(WatchListeningUiEvent.OnNextChapterClick)
        runCurrent()

        // Then
        assertEquals(listOf(moveToGenesis2(shouldPlay = true)), controller.chapterMoves)
        assertEquals(listOf(genesis1, genesis2), requestedChapters)
    }

    @Test
    fun `GIVEN no chapter after this one WHEN tapping the next one THEN does nothing`() = runTest {
        // Given
        prepareScenario()
        runCurrent()
        controller.adjacentChapter = null
        val stateBefore = presenter.uiState.value

        // When
        presenter.onEvent(WatchListeningUiEvent.OnNextChapterClick)
        runCurrent()

        // Then
        assertTrue(controller.chapterMoves.isEmpty())
        assertEquals(listOf(genesis1), requestedChapters)
        assertEquals(stateBefore, presenter.uiState.value)
    }

    @Test
    fun `GIVEN a chapter playing WHEN tapping the next one twice before the server answers THEN moves once`() =
        runTest {
            // Given
            prepareScenario()
            runCurrent()
            controller.adjacentChapter = genesis2
            isServerAnswering.value = false

            // When
            repeat(2) {
                presenter.onEvent(WatchListeningUiEvent.OnNextChapterClick)
                runCurrent()
            }
            isServerAnswering.value = true
            runCurrent()

            // Then
            assertEquals(listOf(moveToGenesis2(shouldPlay = true)), controller.chapterMoves)
        }

    @Test
    fun `GIVEN a chapter playing WHEN the sound goes to another device THEN shows each one by itself`() = runTest {
        // Given
        prepareScenario()
        runCurrent()

        // When
        val shownDevices = listOf(headphones, watchSpeaker, null).map { device ->
            audioOutput.device.value = device
            runCurrent()
            assertIs<WatchListeningUiState.Player>(presenter.uiState.value).outputDevice
        }

        // Then
        assertEquals(listOf(headphones, watchSpeaker, null), shownDevices)
    }

    @Test
    fun `GIVEN a system that never names the device WHEN an output connects THEN plays without waiting for it`() =
        runTest {
            // Given
            prepareScenario(
                isOutputReady = false,
                isDeviceAnswered = false,
            )
            runCurrent()

            // When
            audioOutput.isReady.value = true
            runCurrent()

            // Then
            assertEquals(listOf(dayReading to genesis1), controller.startedDayReadings)
        }

    @Test
    fun `GIVEN a chapter playing WHEN tapping its output THEN opens the list of the system and tracks it`() = runTest {
        // Given
        prepareScenario()
        runCurrent()

        // When
        presenter.onEvent(WatchListeningUiEvent.OnOutputClick)

        // Then
        assertEquals(1, audioOutput.outputPickerOpenings)
        assertEquals(
            listOf("watch_audio_output_clicked" to mapOf<String, Any>("output" to "picker")),
            trackedEvents,
        )
    }

    @Test
    fun `GIVEN a chapter playing WHEN switching its settings off THEN saves and tracks each`() = runTest {
        // Given
        prepareScenario()
        runCurrent()

        // When
        presenter.onEvent(WatchListeningUiEvent.OnAutoNextToggle(isEnabled = false))
        presenter.onEvent(WatchListeningUiEvent.OnWordHighlightToggle(isEnabled = false))

        // Then
        val settings = controller.state.value.settings
        assertEquals(false, settings.isAutoNextEnabled)
        assertEquals(false, settings.isWordHighlightEnabled)
        assertEquals(
            listOf("chapter_listening_auto_next_toggled", "chapter_listening_word_highlight_toggled").map { name ->
                name to mapOf<String, Any>("is_enabled" to false)
            },
            trackedEvents,
        )
    }

    @Test
    fun `GIVEN no audio output WHEN choosing one THEN opens its system screen and tracks the choice`() = runTest {
        // Given
        prepareScenario(isOutputReady = false)
        runCurrent()

        // When
        presenter.onEvent(WatchListeningUiEvent.OnConnectHeadphonesClick)
        presenter.onEvent(WatchListeningUiEvent.OnUseSpeakerClick)

        // Then
        assertEquals(1, audioOutput.headphoneSettingsOpenings)
        assertEquals(1, audioOutput.speakerPickerOpenings)
        assertEquals(
            listOf("headphones", "speaker").map { output ->
                "watch_audio_output_clicked" to mapOf<String, Any>("output" to output)
            },
            trackedEvents,
        )
    }

    @Test
    fun `GIVEN the limit of the day WHEN opening on the phone THEN opens the Pro screen there and says so`() = runTest {
        // Given
        prepareScenario(
            blockReason = ChapterListeningBlockReason.DAILY_LIMIT_REACHED,
            openOnPhoneAnswer = OpenOnPhoneResult.OPENED,
        )
        runCurrent()

        // When
        presenter.onEvent(WatchListeningUiEvent.OnOpenOnPhoneClick)
        runCurrent()

        // Then
        assertEquals(listOf(PhoneDestination.PRO), openedDestinations)
        assertEquals(listOf(openOnPhoneResult(OpenOnPhoneResult.OPENED)), actions)
        assertEquals(
            listOf<Pair<String, Map<String, Any>>>("open_on_phone_clicked" to mapOf("destination" to "pro")),
            trackedEvents,
        )
    }

    @Test
    fun `GIVEN a phone out of reach WHEN opening on the phone THEN says it did not open`() = runTest {
        // Given
        prepareScenario(
            blockReason = ChapterListeningBlockReason.PRO_ONLY,
            openOnPhoneAnswer = OpenOnPhoneResult.PHONE_OUT_OF_REACH,
        )
        runCurrent()

        // When
        presenter.onEvent(WatchListeningUiEvent.OnOpenOnPhoneClick)
        runCurrent()

        // Then
        assertEquals(listOf(openOnPhoneResult(OpenOnPhoneResult.PHONE_OUT_OF_REACH)), actions)
    }

    @Test
    fun `GIVEN a chapter that ended with the next one playing WHEN marking it THEN keeps playing without the offer`() =
        runTest {
            // Given
            prepareScenario()
            runCurrent()
            goOnTo(
                chapter = genesis2,
                finishedChapter = genesis1,
            )

            // When
            presenter.onEvent(WatchListeningUiEvent.OnMarkAsReadClick)
            runCurrent()

            // Then
            assertEquals(
                listOf(
                    MarkRequest(
                        day = day,
                        row = genesisRow(chapterNumber = 1),
                        isRead = true,
                        source = "watch_listening",
                    ),
                ),
                markRequests,
            )
            val player = assertIs<WatchListeningUiState.Player>(presenter.uiState.value)
            assertEquals("GEN 2", player.title)
            assertTrue(player.isPlaying)
            assertEquals(0, controller.stops)
            assertTrue(actions.isEmpty())
        }

    @Test
    fun `GIVEN everything heard WHEN marking the last chapter THEN marks its row and stops the player`() = runTest {
        // Given
        prepareScenario(session = daySession(jonah(4)))
        runCurrent()
        controller.setSession(finishedDaySession())
        runCurrent()

        // When
        presenter.onEvent(WatchListeningUiEvent.OnMarkAsReadClick)
        runCurrent()

        // Then
        assertEquals(
            listOf(wholeBookPassage(BookId.JON)),
            markRequests.map { request -> request.row.passage },
        )
        assertEquals(1, controller.stops)
        assertEquals(listOf<WatchListeningUiAction>(WatchListeningUiAction.Close), actions)
    }

    @Test
    fun `GIVEN a mark that completes the day WHEN everything was heard THEN shows the day completed and closes`() =
        runTest {
            // Given
            prepareScenario(
                session = daySession(jonah(4)),
                isDayCompletedByMark = true,
            )
            runCurrent()
            controller.setSession(finishedDaySession())
            runCurrent()

            // When
            presenter.onEvent(WatchListeningUiEvent.OnMarkAsReadClick)
            runCurrent()

            // Then
            assertEquals(
                listOf(
                    dayCompleteAction(hasMoreToPlay = false),
                    WatchListeningUiAction.Close,
                ),
                actions,
            )
        }

    @Test
    fun `GIVEN a mark that completes the day WHEN the next chapter is playing THEN celebrates and keeps playing`() =
        runTest {
            // Given
            prepareScenario(isDayCompletedByMark = true)
            runCurrent()
            goOnTo(
                chapter = genesis2,
                finishedChapter = genesis1,
            )

            // When
            presenter.onEvent(WatchListeningUiEvent.OnMarkAsReadClick)
            runCurrent()

            // Then
            assertEquals(listOf(dayCompleteAction(hasMoreToPlay = true)), actions)
            assertEquals(1, controller.dismissedFinishOffers)
            assertEquals(0, controller.stops)
        }

    @Test
    fun `GIVEN a mark that completes the day WHEN the next chapter is locked THEN says nothing else will play`() =
        runTest {
            // Given
            prepareScenario(isDayCompletedByMark = true)
            runCurrent()
            controller.updateSession { session ->
                session.copy(
                    status = ListeningStatusModel.NEXT_LOCKED,
                    finishedChapter = genesis1,
                    lockedSegment = wholeChapterSegment(genesis2),
                )
            }
            runCurrent()

            // When
            presenter.onEvent(WatchListeningUiEvent.OnMarkAsReadClick)
            runCurrent()

            // Then
            assertEquals(listOf(dayCompleteAction(hasMoreToPlay = false)), actions)
        }

    @Test
    fun `GIVEN a chapter that does not end its row WHEN marking it THEN marks nothing`() = runTest {
        // Given
        prepareScenario(session = daySession(jonah(1)))
        runCurrent()
        goOnTo(
            chapter = jonah(2),
            finishedChapter = jonah(1),
        )

        // When
        presenter.onEvent(WatchListeningUiEvent.OnMarkAsReadClick)
        runCurrent()

        // Then
        assertTrue(markRequests.isEmpty())
    }

    @Test
    fun `GIVEN a chapter still playing WHEN marking it THEN marks nothing`() = runTest {
        // Given
        prepareScenario()
        runCurrent()

        // When
        presenter.onEvent(WatchListeningUiEvent.OnMarkAsReadClick)
        runCurrent()

        // Then
        assertTrue(markRequests.isEmpty())
        assertEquals(0, controller.stops)
    }

    @Test
    fun `GIVEN a chapter that ended with the next one playing WHEN dismissing THEN keeps playing unmarked`() = runTest {
        // Given
        prepareScenario()
        runCurrent()
        goOnTo(
            chapter = genesis2,
            finishedChapter = genesis1,
        )

        // When
        presenter.onEvent(WatchListeningUiEvent.OnDismissClick)
        runCurrent()

        // Then
        assertEquals("GEN 2", assertIs<WatchListeningUiState.Player>(presenter.uiState.value).title)
        assertEquals(0, controller.stops)
        assertTrue(markRequests.isEmpty())
        assertEquals(
            listOf<Pair<String, Map<String, Any>>>("chapter_listening_finish_offer_dismissed" to emptyMap()),
            trackedEvents,
        )
    }

    @Test
    fun `GIVEN everything heard WHEN dismissing THEN stops the player unmarked and closes`() = runTest {
        // Given
        prepareScenario(session = daySession(jonah(4)))
        runCurrent()
        controller.setSession(finishedDaySession())
        runCurrent()

        // When
        presenter.onEvent(WatchListeningUiEvent.OnDismissClick)
        runCurrent()

        // Then
        assertEquals(1, controller.stops)
        assertTrue(markRequests.isEmpty())
        assertEquals(listOf<WatchListeningUiAction>(WatchListeningUiAction.Close), actions)
    }

    @Test
    fun `GIVEN the next chapter locked after one that ended WHEN dismissing THEN shows the limit of the day`() =
        runTest {
            // Given
            prepareScenario()
            runCurrent()
            controller.updateSession { session ->
                session.copy(
                    status = ListeningStatusModel.NEXT_LOCKED,
                    finishedChapter = genesis1,
                    lockedSegment = wholeChapterSegment(genesis2),
                )
            }
            runCurrent()

            // When
            presenter.onEvent(WatchListeningUiEvent.OnDismissClick)
            runCurrent()

            // Then
            assertEquals(WatchListeningUiState.LimitReached(isFreeChapterUsed = true), presenter.uiState.value)
            assertTrue(actions.isEmpty())
        }

    @Test
    fun `GIVEN a chapter playing WHEN stopping it here THEN closes and tracks it`() = runTest {
        // Given
        prepareScenario()
        runCurrent()

        // When
        presenter.onEvent(WatchListeningUiEvent.OnStopClick)
        runCurrent()

        // Then
        assertEquals(1, controller.stops)
        assertEquals(listOf<WatchListeningUiAction>(WatchListeningUiAction.Close), actions)
        assertEquals(
            listOf<Pair<String, Map<String, Any>>>("chapter_listening_stopped" to mapOf("surface" to "watch_player")),
            trackedEvents,
        )
    }

    @Test
    fun `GIVEN the player opened on what was playing WHEN it stops from elsewhere THEN closes`() = runTest {
        // Given
        prepareScenario(session = daySession(genesis1))
        runCurrent()

        // When
        controller.setSession(null)
        runCurrent()

        // Then
        assertEquals(listOf<WatchListeningUiAction>(WatchListeningUiAction.Close), actions)
    }

    @Test
    fun `GIVEN a player just asked to start WHEN it has no session yet THEN stays open`() = runTest {
        // Given
        prepareScenario()
        controller.isSessionHeldBack = true

        // When
        runCurrent()

        // Then
        assertEquals(1, controller.startedDayReadings.size)
        assertEquals(WatchListeningUiState.Preparing("GEN 1"), presenter.uiState.value)
        assertTrue(actions.isEmpty())
    }

    @Test
    fun `GIVEN a session that came a moment after the start WHEN it stops THEN closes`() = runTest {
        // Given
        prepareScenario()
        controller.isSessionHeldBack = true
        runCurrent()
        controller.setSession(daySession(genesis1))
        runCurrent()

        // When
        controller.setSession(null)
        runCurrent()

        // Then
        assertEquals(listOf<WatchListeningUiAction>(WatchListeningUiAction.Close), actions)
    }

    @Test
    fun `GIVEN a chapter in the reader WHEN playing it by itself THEN remembers the day and row it came from`() =
        runTest {
            // Given
            prepareScenario(rowIndex = 1)

            // When
            runCurrent()

            // Then
            assertEquals(
                WatchListeningOriginModel(
                    day = day,
                    rowIndex = 1,
                    segment = wholeChapterSegment(genesis2),
                ),
                originHolder.origin.value,
            )
        }

    @Test
    fun `GIVEN an unread day WHEN playing its reading THEN remembers no row`() = runTest {
        // Given
        prepareScenario()

        // When
        runCurrent()

        // Then
        assertEquals(listOf(dayReading to genesis1), controller.startedDayReadings)
        assertNull(originHolder.origin.value)
    }

    @Test
    fun `GIVEN a chapter playing from another day WHEN opening it here THEN keeps where it came from`() = runTest {
        // Given
        prepareScenario(
            rowIndex = 1,
            session = listeningSession(
                chapter = genesis2,
                status = ListeningStatusModel.PLAYING,
            ),
        )
        val origin = WatchListeningOriginModel(
            day = otherDay,
            rowIndex = 4,
            segment = wholeChapterSegment(genesis2),
        )
        originHolder.set(origin)

        // When
        runCurrent()

        // Then
        assertNothingAsked()
        assertEquals(origin, originHolder.origin.value)
    }

    @Test
    fun `GIVEN the free chapter already used WHEN opening one from the reader THEN remembers nothing`() = runTest {
        // Given
        prepareScenario(
            rowIndex = 1,
            blockReason = ChapterListeningBlockReason.DAILY_LIMIT_REACHED,
        )

        // When
        runCurrent()

        // Then
        assertEquals(listOf(genesis2), requestedChapters)
        assertNull(originHolder.origin.value)
    }

    private fun assertNothingAsked() {
        assertTrue(requestedChapters.isEmpty())
        assertTrue(controller.startedDayReadings.isEmpty())
        assertTrue(controller.startedSegments.isEmpty())
        assertTrue(actions.isEmpty())
    }

    private fun TestScope.goOnTo(
        chapter: ChapterLocationModel,
        finishedChapter: ChapterLocationModel,
    ) {
        controller.updateSession { session ->
            session.copy(
                segment = wholeChapterSegment(chapter),
                finishedChapter = finishedChapter,
            )
        }
        runCurrent()
    }

    private fun jonah(chapterNumber: Int): ChapterLocationModel = chapterLocation(
        bookId = BookId.JON,
        chapterNumber = chapterNumber,
    )

    private fun daySession(chapter: ChapterLocationModel): ListeningSessionModel = listeningSession(
        chapter = chapter,
        status = ListeningStatusModel.PLAYING,
        day = dayReading,
    )

    private fun finishedDaySession(): ListeningSessionModel = listeningSession(
        chapter = jonah(4),
        status = ListeningStatusModel.FINISHED,
        day = dayReading,
        finishedChapter = jonah(4),
    )

    private fun genesisRow(chapterNumber: Int): WatchDayPassageModel = WatchDayPassageModel(
        passageIndex = 0,
        chapterIndex = chapterNumber - 1,
        passage = chaptersPassage(
            bookId = BookId.GEN,
            chapterNumbers = chapterNumber..chapterNumber,
        ).copy(chapterRanges = chapterNumber.toString()),
    )

    private fun dayCompleteAction(hasMoreToPlay: Boolean): WatchListeningUiAction =
        WatchListeningUiAction.ShowDayComplete(
            day = day,
            hasMoreToPlay = hasMoreToPlay,
        )

    private fun openOnPhoneResult(result: OpenOnPhoneResult): WatchListeningUiAction =
        WatchListeningUiAction.ShowOpenOnPhoneResult(result)

    private fun controlEvent(control: String): Pair<String, Map<String, Any>> =
        "chapter_listening_control_clicked" to mapOf(
            "control" to control,
            "surface" to "watch_player",
        )

    private fun moveToGenesis2(shouldPlay: Boolean): FakeWatchListeningController.ChapterMove =
        FakeWatchListeningController.ChapterMove(
            direction = ChapterDirectionModel.NEXT,
            chapter = genesis2,
            shouldPlay = shouldPlay,
        )

    // With no blockReason the server lets every chapter play.
    private fun TestScope.prepareScenario(
        openedDay: PlanDayLocationModel = day,
        rowIndex: Int? = null,
        readChapters: Set<Int> = emptySet(),
        isJonahRead: Boolean = false,
        session: ListeningSessionModel? = null,
        isOutputReady: Boolean = true,
        isSpeakerOffered: Boolean = true,
        isDeviceAnswered: Boolean = true,
        blockReason: ChapterListeningBlockReason? = null,
        openOnPhoneAnswer: OpenOnPhoneResult = OpenOnPhoneResult.OPENED,
        isDayCompletedByMark: Boolean = false,
    ) {
        planFlow = MutableStateFlow(
            watchPlan(
                weeks = listOf(
                    week(
                        number = 1,
                        days = listOf(
                            planDay(
                                number = 1,
                                passages = listOf(
                                    chaptersPassage(
                                        bookId = BookId.GEN,
                                        chapterNumbers = 1..2,
                                    ),
                                    wholeBookPassage(BookId.JON).copy(isRead = isJonahRead),
                                ),
                            ),
                        ),
                    ),
                ),
                nextDay = day,
            ),
        )
        controller = FakeWatchListeningController(session)
        watchProStatusRepository = FakeWatchProStatusRepository(isPro = false)
        audioOutput = FakeWatchAudioOutput(
            isReady = isOutputReady,
            isSpeakerOffered = isSpeakerOffered,
        )
        permission = blockReason
            ?.let(ChapterListeningPermissionModel::Blocked)
            ?: ChapterListeningPermissionModel.Allowed
        isServerAnswering = MutableStateFlow(true)
        requestedChapters = mutableListOf()
        markRequests = mutableListOf()
        openedDestinations = mutableListOf()
        trackedEvents = mutableListOf()
        originHolder = WatchListeningOriginHolder()
        presenter = WatchListeningPresenter(
            day = openedDay,
            rowIndex = rowIndex,
            coroutineScope = backgroundScope,
            controller = controller,
            watchAudioOutput = if (isDeviceAnswered) audioOutput else UnansweredDeviceAudioOutput(audioOutput),
            isWatchListeningActive = IsWatchListeningActiveUseCase(controller),
            requestChapterListening = { chapter ->
                requestedChapters += chapter
                isServerAnswering.first { isAnswering -> isAnswering }
                permission
            },
            watchListeningUiStateMapper = WatchListeningUiStateMapper(
                getListeningChapterTitle = { chapter -> "${chapter.bookId} ${chapter.chapterNumber}" },
                getListeningTime = GetListeningTimeUseCase(),
            ),
            markDayPassage = { day, row, isRead, source ->
                markRequests += MarkRequest(
                    day = day,
                    row = row,
                    isRead = isRead,
                    source = source,
                )
                isDayCompletedByMark
            },
            openOnPhone = { destination ->
                openedDestinations += destination
                openOnPhoneAnswer
            },
            trackEvent = { name, params -> trackedEvents += name to params },
            getSelectedVersionId = { flowOf(VERSION_ID) },
            watchListeningOriginHolder = originHolder,
            watchProStatusRepository = watchProStatusRepository,
            observeSelectedPlan = { planFlow.filterNotNull() },
            booksRepository = FakeBooksRepository(
                listOf(
                    storedBook(
                        bookId = BookId.GEN,
                        chapterCount = 2,
                        readChapters = readChapters,
                    ),
                    storedBook(
                        bookId = BookId.JON,
                        chapterCount = 4,
                        readChapters = emptySet(),
                    ),
                ),
            ),
            watchListeningDayMapper = WatchListeningDayMapper(WatchDayPassagesMapper(ChaptersRangeMapper())),
        )
        // Unconfined, so it is collecting before the presenter, which may close the screen at once.
        actions = mutableListOf<WatchListeningUiAction>().also { collected ->
            actionsJob = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                presenter.uiAction.collect(collected::add)
            }
        }
    }

    private companion object {
        const val VERSION_ID = "ACF"
    }
}
