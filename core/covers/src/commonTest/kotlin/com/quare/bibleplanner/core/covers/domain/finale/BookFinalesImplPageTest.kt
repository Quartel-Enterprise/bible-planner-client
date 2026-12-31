package com.quare.bibleplanner.core.covers.domain.finale

import com.quare.bibleplanner.core.books.domain.BookCompletionNotifier
import com.quare.bibleplanner.core.books.domain.usecase.GetBookByIdFlowUseCase
import com.quare.bibleplanner.core.books.testing.FakeBooksRepository
import com.quare.bibleplanner.core.books.testing.FakeOwnReadingMarks
import com.quare.bibleplanner.core.covers.domain.model.BookFinaleSupport
import com.quare.bibleplanner.core.covers.domain.model.CoverAnimation
import com.quare.bibleplanner.core.covers.domain.model.CoverKind
import com.quare.bibleplanner.core.covers.testing.FakeCoverRepository
import com.quare.bibleplanner.core.model.NavigationCommand
import com.quare.bibleplanner.core.model.Navigator
import com.quare.bibleplanner.core.model.book.BookChapterModel
import com.quare.bibleplanner.core.model.book.BookDataModel
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.model.navigation.AppBackStack
import com.quare.bibleplanner.core.model.route.BookDetailsNavRoute
import com.quare.bibleplanner.core.model.route.BookFinaleNavRoute
import com.quare.bibleplanner.core.utils.coroutines.ApplicationScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
internal class BookFinalesImplPageTest {
    private val wideCover = CoverAnimation(
        coloredJson = "{}",
        greyJson = null,
    )
    private val ruthPage = BookDetailsNavRoute("RUT")
    private lateinit var finales: BookFinalesImpl
    private lateinit var coversEnabled: MutableStateFlow<Boolean>
    private lateinit var covers: FakeCoverRepository
    private lateinit var books: FakeBooksRepository
    private lateinit var appBackStack: AppBackStack

    // What observeCanPlayOn gave for the page of Ruth, in order.
    private lateinit var canPlay: MutableList<Boolean>

    @Test
    fun `GIVEN the page on top with its cover WHEN observing THEN starts false and then can play`() = runTest {
        // Given
        prepareScenario()

        // When
        observeCanPlay()

        // Then
        assertEquals(listOf(false, true), canPlay)
        assertEquals(listOf(BookId.RUT to CoverKind.BOOK_HEADER), covers.observedCovers)
    }

    @Test
    fun `GIVEN the covers off WHEN observing THEN it can not play`() = runTest {
        // Given
        prepareScenario(areCoversEnabled = false)

        // When
        observeCanPlay()

        // Then
        assertEquals(listOf(false), canPlay)
    }

    @Test
    fun `GIVEN an app that does not draw finales WHEN observing THEN it can not play`() = runTest {
        // Given
        prepareScenario(isDrawn = false)

        // When
        observeCanPlay()

        // Then
        assertEquals(listOf(false), canPlay)
    }

    @Test
    fun `GIVEN the page of another book on top WHEN observing THEN it can not play`() = runTest {
        // Given
        prepareScenario()
        appBackStack.execute(NavigationCommand.Navigate(BookDetailsNavRoute("AMO")))

        // When
        observeCanPlay()

        // Then
        assertEquals(listOf(false), canPlay)
    }

    @Test
    fun `GIVEN a page that can play WHEN a sheet covers it THEN it can not play`() = runTest {
        // Given
        prepareScenario()
        observeCanPlay()

        // When
        appBackStack.execute(NavigationCommand.Navigate(BookFinaleNavRoute("AMO")))
        runCurrent()

        // Then
        assertEquals(listOf(false, true, false), canPlay)
    }

    @Test
    fun `GIVEN a page under a sheet WHEN the sheet closes THEN it can play`() = runTest {
        // Given
        prepareScenario()
        appBackStack.execute(NavigationCommand.Navigate(BookFinaleNavRoute("AMO")))
        observeCanPlay()

        // When
        appBackStack.navigateBack()
        runCurrent()

        // Then
        assertEquals(listOf(false, true), canPlay)
    }

    @Test
    fun `GIVEN a page without its wide cover WHEN the cover arrives THEN it can play only then`() = runTest {
        // Given
        prepareScenario(cover = null)
        observeCanPlay()
        val canPlayBefore = canPlay.toList()

        // When
        covers.cover.value = wideCover
        runCurrent()

        // Then
        assertEquals(listOf(false), canPlayBefore)
        assertEquals(listOf(false, true), canPlay)
    }

    @Test
    fun `GIVEN a page that can play WHEN the covers are turned off THEN it can not play`() = runTest {
        // Given
        prepareScenario()
        observeCanPlay()

        // When
        coversEnabled.value = false
        runCurrent()

        // Then
        assertEquals(listOf(false, true, false), canPlay)
    }

    @Test
    fun `GIVEN the covers off WHEN preparing a book THEN asks for no cover`() = runTest {
        // Given
        prepareScenario(areCoversEnabled = false)

        // When
        val preparation = prepare()

        // Then
        assertTrue(preparation.isActive)
        assertEquals(emptyList(), covers.observedCovers)
    }

    @Test
    fun `GIVEN a book being prepared with the covers off WHEN they turn on THEN asks for its wide cover`() = runTest {
        // Given
        prepareScenario(areCoversEnabled = false)
        prepare()

        // When
        coversEnabled.value = true
        runCurrent()

        // Then
        assertEquals(listOf(BookId.RUT to CoverKind.BOOK_HEADER), covers.observedCovers)
    }

    @Test
    fun `GIVEN a book being prepared WHEN its cover arrives THEN the preparation is over`() = runTest {
        // Given
        prepareScenario(cover = null)
        val preparation = prepare()
        val isWaitingForCover = preparation.isActive

        // When
        covers.cover.value = wideCover
        runCurrent()

        // Then
        assertTrue(isWaitingForCover)
        assertTrue(preparation.isCompleted)
    }

    @Test
    fun `GIVEN a book far from its end WHEN preparing it THEN its cover waits for the last chapters`() = runTest {
        // Given
        prepareScenario(unreadChapters = 4)
        prepare()
        val coversFarFromTheEnd = covers.observedCovers.toList()

        // When
        books.books.value = listOf(createRuth(unreadChapters = 2))
        runCurrent()

        // Then
        assertEquals(emptyList(), coversFarFromTheEnd)
        assertEquals(listOf(BookId.RUT to CoverKind.BOOK_HEADER), covers.observedCovers)
    }

    @Test
    fun `GIVEN a finished book WHEN preparing it THEN asks for no cover`() = runTest {
        // Given
        prepareScenario(unreadChapters = 0)

        // When
        prepare()

        // Then
        assertEquals(emptyList(), covers.observedCovers)
    }

    private fun createRuth(unreadChapters: Int): BookDataModel = BookDataModel(
        id = BookId.RUT,
        chapters = (1..4).map { number ->
            BookChapterModel(
                number = number,
                verses = emptyList(),
                isRead = number > unreadChapters,
                readUpdatedAt = null,
            )
        },
        isRead = unreadChapters == 0,
        isFavorite = false,
    )

    private fun TestScope.observeCanPlay() {
        backgroundScope.launch { finales.observeCanPlayOn(ruthPage).collect { canPlay += it } }
        runCurrent()
    }

    private fun TestScope.prepare(): Job = backgroundScope
        .launch { finales.prepare(BookId.RUT) }
        .also { runCurrent() }

    private fun TestScope.prepareScenario(
        areCoversEnabled: Boolean = true,
        isDrawn: Boolean = true,
        cover: CoverAnimation? = wideCover,
        unreadChapters: Int = 1,
    ) {
        books = FakeBooksRepository(listOf(createRuth(unreadChapters)))
        canPlay = mutableListOf()
        coversEnabled = MutableStateFlow(areCoversEnabled)
        covers = FakeCoverRepository().also { it.cover.value = cover }
        appBackStack = AppBackStack()
        appBackStack.execute(NavigationCommand.Navigate(ruthPage))
        finales = BookFinalesImpl(
            bookCompletionNotifier = BookCompletionNotifier(FakeOwnReadingMarks()),
            observeBookCoverState = { emptyFlow() },
            observeCover = covers::observeCover,
            getBookById = GetBookByIdFlowUseCase(books),
            appBackStack = appBackStack,
            navigator = Navigator(),
            support = BookFinaleSupport(isDrawn = isDrawn),
            observeCoversEnabled = { coversEnabled },
            applicationScope = ApplicationScope(backgroundScope),
        )
        runCurrent()
    }
}
