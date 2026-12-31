package com.quare.bibleplanner.core.covers.domain.finale

import com.quare.bibleplanner.core.books.domain.BookCompletionNotifier
import com.quare.bibleplanner.core.books.domain.usecase.GetBookByIdFlowUseCase
import com.quare.bibleplanner.core.books.testing.FakeBooksRepository
import com.quare.bibleplanner.core.books.testing.FakeOwnReadingMarks
import com.quare.bibleplanner.core.covers.domain.model.BookCoverState
import com.quare.bibleplanner.core.covers.domain.model.BookFinaleState
import com.quare.bibleplanner.core.covers.domain.model.BookFinaleSupport
import com.quare.bibleplanner.core.covers.domain.model.BookFinaleSurface
import com.quare.bibleplanner.core.covers.domain.model.CoverAnimation
import com.quare.bibleplanner.core.covers.domain.model.CoverKind
import com.quare.bibleplanner.core.covers.presentation.finale.BookFinalePlayer
import com.quare.bibleplanner.core.covers.testing.FakeCoverRepository
import com.quare.bibleplanner.core.model.NavigationCommand
import com.quare.bibleplanner.core.model.Navigator
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.model.navigation.AppBackStack
import com.quare.bibleplanner.core.model.route.BookDetailsNavRoute
import com.quare.bibleplanner.core.model.route.BookFinaleNavRoute
import com.quare.bibleplanner.core.model.route.ChapterStudyNavRoute
import com.quare.bibleplanner.core.model.route.MainNavRoute
import com.quare.bibleplanner.core.utils.coroutines.ApplicationScope
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

@OptIn(ExperimentalCoroutinesApi::class)
internal class BookFinalesImplTest {
    private val timeToGetReady = 3.seconds
    private val longTime = 1.minutes
    private val wideCover = CoverAnimation(
        coloredJson = "{}",
        greyJson = null,
    )
    private val ruthSheet = BookFinaleNavRoute("RUT")
    private val amosSheet = BookFinaleNavRoute("AMO")
    private val ruthPage = BookDetailsNavRoute("RUT")
    private lateinit var finales: BookFinalesImpl
    private lateinit var player: BookFinalePlayer
    private lateinit var ownReadingMarks: FakeOwnReadingMarks
    private lateinit var completionNotifier: BookCompletionNotifier
    private lateinit var coversEnabled: MutableSharedFlow<Boolean>
    private lateinit var finaleState: MutableStateFlow<BookFinaleState?>
    private lateinit var covers: FakeCoverRepository
    private lateinit var appBackStack: AppBackStack
    private var overCount = 0

    // Each settled book, with whether a finale was still being presented when it was told.
    private lateinit var settledBooks: MutableList<Pair<BookId, Boolean>>

    @Test
    fun `GIVEN a book finished before WHEN a mark finishes two more THEN gives only these in order`() = runTest {
        // Given
        prepareScenario()
        completionNotifier.onBookCompleted(BookId.GEN)

        // When
        val finishedBooks = finales.findFinishedBy {
            completionNotifier.onBookCompleted(BookId.RUT)
            completionNotifier.onBookCompleted(BookId.AMO)
        }

        // Then
        assertEquals(listOf(BookId.RUT, BookId.AMO), finishedBooks)
    }

    @Test
    fun `GIVEN two marks at once WHEN each finishes a book THEN each gives only its own`() = runTest {
        // Given
        prepareScenario()
        val firstSave = CompletableDeferred<Unit>()

        // When
        val first = async {
            finales.findFinishedBy {
                firstSave.await()
                completionNotifier.onBookCompleted(BookId.RUT)
            }
        }
        val second = async { finales.findFinishedBy { completionNotifier.onBookCompleted(BookId.AMO) } }
        runCurrent()
        firstSave.complete(Unit)

        // Then
        assertEquals(listOf(BookId.RUT) to listOf(BookId.AMO), first.await() to second.await())
    }

    @Test
    fun `GIVEN a book finished before WHEN a mark finishes none THEN gives an empty list`() = runTest {
        // Given
        prepareScenario()
        completionNotifier.onBookCompleted(BookId.GEN)
        var markCount = 0

        // When
        val finishedBooks = finales.findFinishedBy { markCount += 1 }

        // Then
        assertEquals(emptyList(), finishedBooks)
        assertEquals(1, markCount)
    }

    @Test
    fun `GIVEN a book finished before WHEN a mark finishes it again THEN gives it again`() = runTest {
        // Given
        prepareScenario()
        completionNotifier.onBookCompleted(BookId.RUT)

        // When
        val finishedBooks = finales.findFinishedBy { completionNotifier.onBookCompleted(BookId.RUT) }

        // Then
        assertEquals(listOf(BookId.RUT), finishedBooks)
    }

    @Test
    fun `GIVEN chapters brought by a sync WHEN they finish a book THEN gives an empty list`() = runTest {
        // Given
        prepareScenario()
        ownReadingMarks.onSyncApplied()

        // When
        val finishedBooks = finales.findFinishedBy { completionNotifier.onBookCompleted(BookId.RUT) }

        // Then
        assertEquals(emptyList(), finishedBooks)
    }

    @Test
    fun `GIVEN two books finished at once WHEN presenting THEN opens the sheet of the last one only`() = runTest {
        // Given
        prepareScenario()

        // When
        present(BookId.AMO, BookId.RUT)

        // Then
        assertEquals(listOf(MainNavRoute, ruthSheet), appBackStack.entries.value)
    }

    @Test
    fun `GIVEN a sheet open WHEN time passes THEN the presentation goes on and nothing is settled`() = runTest {
        // Given
        prepareScenario()
        val presentation = present(BookId.RUT)

        // When
        advanceTimeBy(longTime)

        // Then
        assertTrue(presentation.isActive)
        assertTrue(finales.isPresenting)
        assertEquals(emptyList(), settledBooks)
    }

    @Test
    fun `GIVEN a sheet open WHEN it closes THEN the presentation is over before the book is settled`() = runTest {
        // Given
        prepareScenario()
        val presentation = present(BookId.AMO, BookId.RUT)

        // When
        appBackStack.navigateBack()
        runCurrent()

        // Then
        assertTrue(presentation.isCompleted)
        assertFalse(finales.isPresenting)
        assertEquals(listOf(MainNavRoute), appBackStack.entries.value)
        assertEquals(listOf(BookId.RUT to false), settledBooks)
    }

    @Test
    fun `GIVEN a sheet open WHEN a screen opens over it THEN the presentation goes on`() = runTest {
        // Given
        prepareScenario()
        val presentation = present(BookId.RUT)

        // When
        appBackStack.execute(NavigationCommand.Navigate(ruthPage))
        runCurrent()

        // Then
        assertTrue(ruthSheet in appBackStack.entries.value)
        assertTrue(presentation.isActive)
        assertEquals(emptyList(), settledBooks)
    }

    @Test
    fun `GIVEN no finished book WHEN presenting THEN returns at once and settles nothing`() = runTest {
        // Given
        prepareScenario()

        // When
        finales.presentLastOf(
            finishedBooks = emptyList(),
            onOver = ::onOver,
        )

        // Then
        assertNothingPresented()
    }

    @Test
    fun `GIVEN the covers off WHEN presenting THEN returns at once and settles nothing`() = runTest {
        // Given
        prepareScenario(areCoversEnabled = false)

        // When
        presentRuth()

        // Then
        assertNothingPresented()
    }

    @Test
    fun `GIVEN a flag not answered yet WHEN presenting THEN returns at once and settles nothing`() = runTest {
        // Given
        prepareScenario(areCoversEnabled = null)

        // When
        presentRuth()

        // Then
        assertFalse(finales.areShown.value)
        assertNothingPresented()
    }

    @Test
    fun `GIVEN an app that does not draw finales WHEN presenting THEN returns at once and settles nothing`() = runTest {
        // Given
        prepareScenario(isDrawn = false)

        // When
        presentRuth()

        // Then
        assertFalse(finales.areShown.value)
        assertNothingPresented()
    }

    @Test
    fun `GIVEN a flag not answered yet WHEN it answers on THEN the finales are shown`() = runTest {
        // Given
        prepareScenario(areCoversEnabled = null)

        // When
        coversEnabled.emit(true)
        runCurrent()

        // Then
        assertTrue(finales.areShown.value)
    }

    @Test
    fun `GIVEN the wide cover missing WHEN presenting THEN gives up after three seconds and settles the book`() =
        runTest {
            // Given
            prepareScenario(cover = null)

            // When
            presentRuth()

            // Then
            assertEquals(timeToGetReady.inWholeMilliseconds, currentTime)
            assertSettledWithoutSheet()
        }

    @Test
    fun `GIVEN a cover that came too late WHEN it arrives THEN no sheet opens`() = runTest {
        // Given
        prepareScenario(cover = null)
        presentRuth()

        // When
        covers.cover.value = wideCover
        runCurrent()

        // Then
        assertSettledWithoutSheet()
    }

    @Test
    fun `GIVEN the wide cover still downloading WHEN it arrives in time THEN opens the sheet`() = runTest {
        // Given
        prepareScenario(cover = null)
        present(BookId.RUT)
        advanceTimeBy(2.seconds)
        val routesBefore = appBackStack.entries.value

        // When
        covers.cover.value = wideCover
        runCurrent()

        // Then
        assertEquals(listOf(MainNavRoute), routesBefore)
        assertEquals(listOf(MainNavRoute, ruthSheet), appBackStack.entries.value)
        assertEquals(listOf(BookId.RUT to CoverKind.BOOK_HEADER), covers.observedCovers)
    }

    @Test
    fun `GIVEN a presentation getting ready WHEN nothing is on screen yet THEN it is already presenting`() = runTest {
        // Given
        prepareScenario(cover = null)

        // When
        present(BookId.RUT)

        // Then
        assertEquals(listOf(MainNavRoute), appBackStack.entries.value)
        assertTrue(finales.isPresenting)
        assertEquals(emptyList(), settledBooks)
    }

    @Test
    fun `GIVEN a finale already seen WHEN presenting THEN opens no sheet and settles the book`() = runTest {
        // Given
        prepareScenario(finale = BookFinaleState.SEEN)

        // When
        presentRuth()

        // Then
        assertSettledWithoutSheet()
        assertEquals(0L, currentTime)
    }

    @Test
    fun `GIVEN a mark still being stored WHEN the finale starts waiting to be seen THEN opens the sheet`() = runTest {
        // Given
        prepareScenario(finale = BookFinaleState.NOT_FINISHED)
        present(BookId.RUT)

        // When
        finaleState.value = BookFinaleState.WAITING_TO_BE_SEEN
        runCurrent()

        // Then
        assertEquals(listOf(MainNavRoute, ruthSheet), appBackStack.entries.value)
    }

    @Test
    fun `GIVEN a finale getting ready WHEN another screen opens meanwhile THEN no sheet covers it`() = runTest {
        // Given
        prepareScenario(cover = null)
        val presentation = present(BookId.RUT)
        appBackStack.execute(NavigationCommand.Navigate(ruthPage))

        // When
        covers.cover.value = wideCover
        runCurrent()

        // Then
        assertEquals(listOf(MainNavRoute, ruthPage), appBackStack.entries.value)
        assertTrue(presentation.isCompleted)
        assertFalse(finales.isPresenting)
        assertEquals(listOf(BookId.RUT to false), settledBooks)
        assertEquals(0, overCount)
    }

    @Test
    fun `GIVEN a finale getting ready WHEN the study beside the reader changes THEN the sheet still opens`() = runTest {
        // Given
        prepareScenario(cover = null)
        present(BookId.RUT)
        val study = ChapterStudyNavRoute(
            bookId = "RUT",
            chapterNumber = 4,
            isCompanion = true,
        )
        appBackStack.restore(listOf(MainNavRoute, study))

        // When
        covers.cover.value = wideCover
        runCurrent()

        // Then
        assertEquals(listOf(MainNavRoute, study, ruthSheet), appBackStack.entries.value)
    }

    @Test
    fun `GIVEN a finale getting ready WHEN the person goes back THEN no sheet opens over where they went`() = runTest {
        // Given
        prepareScenario(cover = null)
        appBackStack.execute(NavigationCommand.Navigate(ruthPage))
        present(BookId.RUT)
        appBackStack.navigateBack()

        // When
        covers.cover.value = wideCover
        runCurrent()

        // Then
        assertEquals(listOf(MainNavRoute), appBackStack.entries.value)
        assertEquals(0, overCount)
    }

    @Test
    fun `GIVEN the sheet open WHEN it closes THEN what comes after runs once`() = runTest {
        // Given
        prepareScenario()
        present(BookId.RUT)
        val overCountWhileOpen = overCount

        // When
        appBackStack.navigateBack()
        runCurrent()

        // Then
        assertEquals(0 to 1, overCountWhileOpen to overCount)
    }

    @Test
    fun `GIVEN two calls together WHEN presenting THEN opens one sheet at a time`() = runTest {
        // Given
        prepareScenario()
        val first = present(BookId.RUT)
        val second = present(BookId.AMO)

        // When
        advanceTimeBy(longTime)

        // Then
        assertEquals(1, appBackStack.entries.value.count { route -> route is BookFinaleNavRoute })
        assertTrue(first.isActive)
        assertTrue(second.isActive)
    }

    @Test
    fun `GIVEN two calls made before any sheet opened WHEN the first closes THEN the second opens`() = runTest {
        // Given
        prepareScenario(cover = null)
        val first = present(BookId.RUT)
        val second = present(BookId.AMO)
        covers.cover.value = wideCover
        runCurrent()
        val routesOfFirst = appBackStack.entries.value

        // When
        appBackStack.navigateBack()
        runCurrent()

        // Then
        assertEquals(listOf(MainNavRoute, ruthSheet), routesOfFirst)
        assertEquals(listOf(MainNavRoute, amosSheet), appBackStack.entries.value)
        assertTrue(first.isCompleted)
        assertTrue(second.isActive)
        assertTrue(finales.isPresenting)
    }

    @Test
    fun `GIVEN a sheet open WHEN the caller is cancelled THEN it is not presenting and settles the book`() = runTest {
        // Given
        prepareScenario()
        val presentation = present(BookId.RUT)

        // When
        presentation.cancel()
        runCurrent()

        // Then
        assertFalse(finales.isPresenting)
        assertEquals(listOf(BookId.RUT to false), settledBooks)
        assertEquals(0, overCount)
    }

    @Test
    fun `GIVEN a caller cancelled while getting ready WHEN another book is presented THEN its sheet opens`() = runTest {
        // Given
        prepareScenario(cover = null)
        present(BookId.RUT).cancel()
        runCurrent()
        covers.cover.value = wideCover

        // When
        present(BookId.AMO)

        // Then
        assertEquals(listOf(MainNavRoute, amosSheet), appBackStack.entries.value)
    }

    @Test
    fun `GIVEN a finale playing on the page WHEN time passes THEN waits for it with no sheet`() = runTest {
        // Given
        prepareScenario()
        val presentation = awaitOnPage()
        startPlayer()

        // When
        advanceTimeBy(longTime)

        // Then
        assertTrue(presentation.isActive)
        assertTrue(finales.isPresenting)
        assertEquals(emptyList(), settledBooks)
        assertEquals(listOf(MainNavRoute), appBackStack.entries.value)
    }

    @Test
    fun `GIVEN a finale playing on the page WHEN it ends THEN returns and settles the book`() = runTest {
        // Given
        prepareScenario()
        val presentation = awaitOnPage()
        startPlayer()
        runCurrent()

        // When
        player.onEnd()
        runCurrent()

        // Then
        assertTrue(presentation.isCompleted)
        assertSettledWithoutSheet()
    }

    @Test
    fun `GIVEN a finale that never starts on the page WHEN waiting THEN returns after three seconds and settles`() =
        runTest {
            // Given
            prepareScenario()

            // When
            finales.awaitOnPage(
                finishedBooks = listOf(BookId.RUT),
                step = player.step,
                onOver = ::onOver,
            )

            // Then
            assertEquals(timeToGetReady.inWholeMilliseconds, currentTime)
            assertSettledWithoutSheet()
        }

    @Test
    fun `GIVEN the covers off WHEN waiting on the page THEN returns at once and settles nothing`() = runTest {
        // Given
        prepareScenario(areCoversEnabled = false)

        // When
        finales.awaitOnPage(
            finishedBooks = listOf(BookId.RUT),
            step = player.step,
            onOver = ::onOver,
        )

        // Then
        assertNothingPresented()
    }

    private fun TestScope.present(vararg books: BookId): Job = backgroundScope
        .launch {
            finales.presentLastOf(
                finishedBooks = books.toList(),
                onOver = ::onOver,
            )
        }.also { runCurrent() }

    private fun TestScope.awaitOnPage(): Job = backgroundScope
        .launch {
            finales.awaitOnPage(
                finishedBooks = listOf(BookId.RUT),
                step = player.step,
                onOver = ::onOver,
            )
        }.also { runCurrent() }

    private suspend fun presentRuth() {
        finales.presentLastOf(
            finishedBooks = listOf(BookId.RUT),
            onOver = ::onOver,
        )
    }

    private fun onOver() {
        overCount++
    }

    private fun startPlayer() {
        player.update(
            finale = BookFinaleState.WAITING_TO_BE_SEEN,
            canPlay = true,
        )
    }

    private fun TestScope.assertNothingPresented() {
        assertEquals(0L, currentTime)
        assertEquals(listOf(MainNavRoute), appBackStack.entries.value)
        assertFalse(finales.isPresenting)
        assertEquals(emptyList(), settledBooks)
        assertEquals(1, overCount)
    }

    private fun assertSettledWithoutSheet() {
        assertEquals(listOf(MainNavRoute), appBackStack.entries.value)
        assertFalse(finales.isPresenting)
        assertEquals(listOf(BookId.RUT to false), settledBooks)
        assertEquals(1, overCount)
    }

    private fun TestScope.prepareScenario(
        areCoversEnabled: Boolean? = true,
        isDrawn: Boolean = true,
        cover: CoverAnimation? = wideCover,
        finale: BookFinaleState = BookFinaleState.WAITING_TO_BE_SEEN,
    ) {
        ownReadingMarks = FakeOwnReadingMarks(hasMarked = true)
        completionNotifier = BookCompletionNotifier(ownReadingMarks)
        coversEnabled = MutableSharedFlow(replay = 1)
        areCoversEnabled?.let(coversEnabled::tryEmit)
        finaleState = MutableStateFlow(finale)
        covers = FakeCoverRepository().also { it.cover.value = cover }
        appBackStack = AppBackStack()
        val navigator = Navigator()
        val applicationScope = ApplicationScope(backgroundScope)
        finales = BookFinalesImpl(
            bookCompletionNotifier = completionNotifier,
            observeBookCoverState = { bookId ->
                finaleState.map { state ->
                    state?.let {
                        BookCoverState(
                            bookId = bookId,
                            readShare = 1f,
                            finale = it,
                        )
                    }
                }
            },
            observeCover = covers::observeCover,
            getBookById = GetBookByIdFlowUseCase(FakeBooksRepository(emptyList())),
            appBackStack = appBackStack,
            navigator = navigator,
            support = BookFinaleSupport(isDrawn = isDrawn),
            observeCoversEnabled = { coversEnabled },
            applicationScope = applicationScope,
        )
        player = BookFinalePlayer(
            bookId = BookId.RUT,
            surface = BookFinaleSurface.PAGE,
            markBookFinaleSeen = {},
            applicationScope = applicationScope,
            trackEvent = { _, _ -> },
        )
        settledBooks = mutableListOf()
        backgroundScope.launch { appBackStack.follow(navigator.commands) }
        // Unconfined, so each book is recorded at the moment it is told.
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            finales.settledBooks.collect { book -> settledBooks += book to finales.isPresenting }
        }
        runCurrent()
    }
}
