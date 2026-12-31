package com.quare.bibleplanner.feature.bookdetails.presentation.viewmodel

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModelStore
import com.quare.bibleplanner.core.covers.domain.finale.BookFinales
import com.quare.bibleplanner.core.covers.domain.model.BookFinaleStep
import com.quare.bibleplanner.core.model.book.BookDataModel
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsEventNames
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsParams
import com.quare.bibleplanner.core.provider.room.db.AppDatabase
import com.quare.bibleplanner.feature.bookdetails.fixture.BookDetailsPage
import com.quare.bibleplanner.feature.bookdetails.fixture.COMPLETED_AT
import com.quare.bibleplanner.feature.bookdetails.fixture.FakeCoverSources
import com.quare.bibleplanner.feature.bookdetails.fixture.createInMemoryDatabase
import com.quare.bibleplanner.feature.bookdetails.fixture.finishedCover
import com.quare.bibleplanner.feature.bookdetails.fixture.finishedRuth
import com.quare.bibleplanner.feature.bookdetails.fixture.halfReadRuth
import com.quare.bibleplanner.feature.bookdetails.fixture.ruthVerses
import com.quare.bibleplanner.feature.bookdetails.fixture.seenCover
import com.quare.bibleplanner.feature.bookdetails.presentation.model.BookDetailsUiEvent
import com.quare.bibleplanner.feature.bookdetails.presentation.model.BookDetailsUiState
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.filterIsInstance
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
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
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
internal class BookDetailsViewModelFinaleTest {
    private val testDispatcher = StandardTestDispatcher()
    private lateinit var database: AppDatabase
    private lateinit var sources: FakeCoverSources
    private lateinit var finales: SignalingBookFinales
    private lateinit var page: BookDetailsPage

    private val finaleReplayed: Pair<String, Map<String, Any>> = AnalyticsEventNames.BOOK_FINALE_REPLAYED to mapOf(
        AnalyticsParams.BOOK_ID to "rut",
        AnalyticsParams.SURFACE to "page",
    )

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        database = createInMemoryDatabase()
    }

    @AfterTest
    fun tearDown() {
        database.close()
        Dispatchers.resetMain()
    }

    @Test
    fun `GIVEN a book finished elsewhere WHEN opening its page THEN plays the finale as a first visit`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()

            // When
            val state = successState()

            // Then
            assertTrue(state.isFinalePlaying)
            assertEquals(finishedCover, state.cover)
            assertEquals(listOf(finaleShown(reason = "first_visit")), page.trackedEvents)
        }

    @Test
    fun `GIVEN an unfinished book open WHEN it is finished elsewhere THEN plays the finale as a first visit`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(books = listOf(halfReadRuth))

            // When
            setBook(finishedRuth)

            // Then
            assertTrue(successState().isFinalePlaying)
            assertEquals(listOf(finaleShown(reason = "first_visit")), page.trackedEvents)
        }

    @Test
    fun `GIVEN an unfinished book WHEN marking all as read THEN plays the finale as just finished`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(books = listOf(halfReadRuth))

            // When
            sendEvent(BookDetailsUiEvent.OnMarkAllReadClick)
            setBook(finishedRuth)
            page.loginNudgeRequests.first { it == 1 }

            // Then
            assertTrue(successState().isFinalePlaying)
            assertEquals(finaleShown(reason = "just_finished"), page.trackedEvents.last())
        }

    @Test
    fun `GIVEN an unfinished book WHEN opening its page THEN plays nothing`() = runTest(testDispatcher) {
        // Given
        prepareScenario(books = listOf(halfReadRuth))

        // When
        val state = successState()

        // Then
        assertFalse(state.isFinalePlaying)
        assertTrue(page.trackedEvents.isEmpty())
    }

    @Test
    fun `GIVEN a finale already seen WHEN opening the page THEN shows it without playing`() = runTest(testDispatcher) {
        // Given
        prepareScenario(isFinaleSeen = true)

        // When
        val state = successState()

        // Then
        assertFalse(state.isFinalePlaying)
        assertEquals(seenCover, state.cover)
        assertTrue(page.trackedEvents.isEmpty())
    }

    @Test
    fun `GIVEN the covers off WHEN opening a finished book THEN plays nothing`() = runTest(testDispatcher) {
        // Given
        prepareScenario(areCoversEnabled = false)

        // When
        val state = successState()

        // Then
        assertFalse(state.isFinalePlaying)
        assertNull(state.cover)
        assertTrue(page.trackedEvents.isEmpty())
    }

    @Test
    fun `GIVEN a page that can not play yet WHEN opening a finished book THEN keeps the finale hidden`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(canPlay = false)

            // When
            val state = successState()

            // Then
            assertFalse(state.isFinalePlaying)
            assertEquals(finishedCover, state.cover)
            assertTrue(page.trackedEvents.isEmpty())
        }

    @Test
    fun `GIVEN a finale waiting for the page WHEN the page can play THEN starts by itself`() = runTest(testDispatcher) {
        // Given
        prepareScenario(canPlay = false)

        // When
        sources.bookFinales.canPlay.value = true
        runCurrent()

        // Then
        assertTrue(successState().isFinalePlaying)
        assertEquals(listOf(finaleShown(reason = "first_visit")), page.trackedEvents)
    }

    @Test
    fun `GIVEN the animations setting still loading WHEN opening a finished book THEN plays nothing yet`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(areAnimationsEnabled = null)

            // When
            val state = successState()

            // Then
            assertFalse(state.isFinalePlaying)
            assertTrue(page.trackedEvents.isEmpty())
        }

    @Test
    fun `GIVEN the animations setting still loading WHEN it answers THEN starts with the animations on`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(areAnimationsEnabled = null)
            val states = collectStates()

            // When
            sources.animationsEnabled.value = true
            runCurrent()

            // Then
            assertEquals(
                listOf(false to false, true to true),
                states.map { it.isFinalePlaying to it.areCoverAnimationsEnabled },
            )
        }

    @Test
    fun `GIVEN the finale playing WHEN it ends THEN marks it seen and keeps the cover on it until that is stored`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()

            // When
            sendEvent(BookDetailsUiEvent.OnFinaleEnd)

            // Then
            assertEquals(listOf(BookId.RUT), page.finalesMarkedSeen)
            assertTrue(successState().isFinalePlaying)
            assertEquals(finishedCover, successState().cover)
            assertEquals(finaleEnded(isEarly = false), page.trackedEvents.last())
        }

    @Test
    fun `GIVEN the finale ended WHEN it is stored as seen THEN no state shows the cover without the finale`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            val states = collectStates()
            sendEvent(BookDetailsUiEvent.OnFinaleEnd)

            // When
            sources.setFinaleSeen(BookId.RUT)
            runCurrent()

            // Then
            assertEquals(
                listOf(true to false, false to true),
                states.map { it.isFinalePlaying to it.cover?.isFinaleVisible },
            )
        }

    @Test
    fun `GIVEN nothing playing WHEN the screen tells an end THEN marks nothing as seen`() = runTest(testDispatcher) {
        // Given
        prepareScenario(canPlay = false)

        // When
        sendEvent(BookDetailsUiEvent.OnFinaleEnd)

        // Then
        assertTrue(page.finalesMarkedSeen.isEmpty())
        assertTrue(page.trackedEvents.isEmpty())
    }

    @Test
    fun `GIVEN the finale playing WHEN a chapter is unmarked THEN stops without counting it as seen`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()

            // When
            setBook(halfReadRuth)

            // Then
            assertFalse(successState().isFinalePlaying)
            assertTrue(page.finalesMarkedSeen.isEmpty())
        }

    @Test
    fun `GIVEN the finale playing WHEN the covers turn off THEN stops playing`() = runTest(testDispatcher) {
        // Given
        prepareScenario()

        // When
        sources.coversEnabled.value = false
        runCurrent()

        // Then
        assertFalse(successState().isFinalePlaying)
        assertNull(successState().cover)
    }

    @Test
    fun `GIVEN a finale already seen WHEN tapping the cover THEN plays it again and tracks only the replay`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(isFinaleSeen = true)

            // When
            sendEvent(BookDetailsUiEvent.OnCoverClick)

            // Then
            assertTrue(successState().isFinalePlaying)
            assertEquals(listOf(finaleReplayed), page.trackedEvents)
        }

    @Test
    fun `GIVEN the finale playing again WHEN tapping the cover THEN tracks no other replay`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(isFinaleSeen = true)
            sendEvent(BookDetailsUiEvent.OnCoverClick)

            // When
            sendEvent(BookDetailsUiEvent.OnCoverClick)

            // Then
            assertTrue(successState().isFinalePlaying)
            assertEquals(listOf(finaleReplayed), page.trackedEvents)
        }

    @Test
    fun `GIVEN the finale playing again WHEN it ends THEN stops at once and stays seen`() = runTest(testDispatcher) {
        // Given
        prepareScenario(isFinaleSeen = true)
        sendEvent(BookDetailsUiEvent.OnCoverClick)

        // When
        sendEvent(BookDetailsUiEvent.OnFinaleEnd)

        // Then
        assertFalse(successState().isFinalePlaying)
        assertEquals(seenCover, successState().cover)
        assertEquals(listOf(finaleReplayed), page.trackedEvents)
    }

    @Test
    fun `GIVEN a finale not seen yet WHEN tapping the cover THEN plays and tracks nothing`() = runTest(testDispatcher) {
        // Given
        prepareScenario(canPlay = false)

        // When
        sendEvent(BookDetailsUiEvent.OnCoverClick)

        // Then
        assertFalse(successState().isFinalePlaying)
        assertTrue(page.trackedEvents.isEmpty())
    }

    @Test
    fun `GIVEN an unfinished book WHEN tapping the cover THEN plays and tracks nothing`() = runTest(testDispatcher) {
        // Given
        prepareScenario(books = listOf(halfReadRuth))

        // When
        sendEvent(BookDetailsUiEvent.OnCoverClick)

        // Then
        assertFalse(successState().isFinalePlaying)
        assertTrue(page.trackedEvents.isEmpty())
    }

    @Test
    fun `GIVEN the first showing playing WHEN tapping the cover THEN tracks no replay`() = runTest(testDispatcher) {
        // Given
        prepareScenario()

        // When
        sendEvent(BookDetailsUiEvent.OnCoverClick)

        // Then
        assertTrue(successState().isFinalePlaying)
        assertEquals(listOf(finaleShown(reason = "first_visit")), page.trackedEvents)
    }

    @Test
    fun `GIVEN the covers off WHEN tapping where the cover was THEN plays and tracks nothing`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(
                areCoversEnabled = false,
                isFinaleSeen = true,
            )

            // When
            sendEvent(BookDetailsUiEvent.OnCoverClick)

            // Then
            assertFalse(successState().isFinalePlaying)
            assertTrue(page.trackedEvents.isEmpty())
        }

    @Test
    fun `GIVEN the mark finishes the book WHEN its finale is not over THEN does not ask for the login nudge yet`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(books = listOf(halfReadRuth))
            sources.bookFinales.booksFinishedByMark = listOf(BookId.RUT)
            sources.bookFinales.presentationGate = CompletableDeferred()

            // When
            sendEvent(BookDetailsUiEvent.OnMarkAllReadClick)
            val finishedBooks = finales.booksAwaitedOnPage.await()
            runCurrent()

            // Then
            assertEquals(listOf(BookId.RUT), finishedBooks)
            assertEquals(0, page.loginNudgeRequests.value)
        }

    @Test
    fun `GIVEN the login nudge waiting for the finale WHEN the finale is over THEN asks for it once`() =
        runTest(testDispatcher) {
            // Given
            val finaleOver = CompletableDeferred<Unit>()
            prepareScenario(books = listOf(halfReadRuth))
            sources.bookFinales.booksFinishedByMark = listOf(BookId.RUT)
            sources.bookFinales.presentationGate = finaleOver
            sendEvent(BookDetailsUiEvent.OnMarkAllReadClick)
            finales.booksAwaitedOnPage.await()

            // When
            finaleOver.complete(Unit)
            runCurrent()

            // Then
            assertEquals(1, page.loginNudgeRequests.value)
        }

    @Test
    fun `GIVEN a finished book WHEN unmarking all THEN waits for no book and asks for the login nudge`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(isFinaleSeen = true)
            sendEvent(BookDetailsUiEvent.OnToggleAllChapters)

            // When
            sendEvent(BookDetailsUiEvent.OnUnmarkAllConfirm)
            page.loginNudgeRequests.first { it == 1 }

            // Then
            assertEquals(emptyList(), finales.booksAwaitedOnPage.await())
            assertFalse(successState().isFinalePlaying)
        }

    @Test
    fun `GIVEN the finale playing WHEN leaving the page THEN counts it as seen before its end`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()

            // When
            leavePage()

            // Then
            assertEquals(listOf(BookId.RUT), page.finalesMarkedSeen)
            assertEquals(finaleEnded(isEarly = true), page.trackedEvents.last())
        }

    @Test
    fun `GIVEN a cover that could not be drawn WHEN leaving the page THEN keeps the finale for the next visit`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            sendEvent(BookDetailsUiEvent.OnCoverFail)

            // When
            leavePage()

            // Then
            assertTrue(page.finalesMarkedSeen.isEmpty())
        }

    @Test
    fun `GIVEN a finale that never started WHEN leaving the page THEN keeps it for the next visit`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(canPlay = false)

            // When
            leavePage()

            // Then
            assertTrue(page.finalesMarkedSeen.isEmpty())
            assertTrue(page.trackedEvents.isEmpty())
        }

    private fun finaleShown(reason: String): Pair<String, Map<String, Any>> =
        AnalyticsEventNames.BOOK_FINALE_SHOWN to mapOf(
            AnalyticsParams.BOOK_ID to "rut",
            AnalyticsParams.SURFACE to "page",
            AnalyticsParams.REASON to reason,
        )

    private fun finaleEnded(isEarly: Boolean): Pair<String, Map<String, Any>> =
        AnalyticsEventNames.BOOK_FINALE_ENDED to mapOf(
            AnalyticsParams.BOOK_ID to "rut",
            AnalyticsParams.SURFACE to "page",
            AnalyticsParams.IS_EARLY to isEarly,
        )

    private fun successState(): BookDetailsUiState.Success =
        assertIs<BookDetailsUiState.Success>(page.viewModel.uiState.value)

    private fun TestScope.collectStates(): List<BookDetailsUiState.Success> {
        val states = mutableListOf<BookDetailsUiState.Success>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            page.viewModel.uiState
                .filterIsInstance<BookDetailsUiState.Success>()
                .collect(states::add)
        }
        return states
    }

    private fun TestScope.setBook(book: BookDataModel) {
        page.repository.books.value = listOf(book)
        runCurrent()
    }

    private fun TestScope.sendEvent(event: BookDetailsUiEvent) {
        page.viewModel.onEvent(event)
        runCurrent()
    }

    private fun TestScope.leavePage() {
        ViewModelStore().apply { put("page", page.viewModel) }.clear()
        runCurrent()
    }

    private fun TestScope.prepareScenario(
        books: List<BookDataModel> = listOf(finishedRuth),
        areCoversEnabled: Boolean = true,
        areAnimationsEnabled: Boolean? = true,
        isFinaleSeen: Boolean = false,
        canPlay: Boolean = true,
    ) {
        sources = FakeCoverSources(
            areCoversEnabled = areCoversEnabled,
            areAnimationsEnabled = areAnimationsEnabled,
            seenCompletions = if (isFinaleSeen) mapOf(BookId.RUT to COMPLETED_AT) else emptyMap(),
            verses = ruthVerses,
        )
        sources.bookFinales.canPlay.value = canPlay
        finales = SignalingBookFinales(sources.bookFinales)
        page = BookDetailsPage(
            scope = backgroundScope,
            database = database,
            bookId = BookId.RUT,
            books = books,
            savedStateHandle = SavedStateHandle(),
            covers = sources.createCovers(),
            bookFinales = finales,
        )
        runCurrent()
    }
}

// Why: the mark runs on the database's own thread, so a test needs to be told when the page starts to wait.
private class SignalingBookFinales(
    private val bookFinales: BookFinales,
) : BookFinales by bookFinales {
    val booksAwaitedOnPage = CompletableDeferred<List<BookId>>()

    override suspend fun awaitOnPage(
        finishedBooks: List<BookId>,
        step: StateFlow<BookFinaleStep>,
        onOver: suspend () -> Unit,
    ) {
        booksAwaitedOnPage.complete(finishedBooks)
        bookFinales.awaitOnPage(
            finishedBooks = finishedBooks,
            step = step,
            onOver = onOver,
        )
    }
}
