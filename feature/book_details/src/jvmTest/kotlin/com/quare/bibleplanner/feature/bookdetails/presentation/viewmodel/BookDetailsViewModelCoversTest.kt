package com.quare.bibleplanner.feature.bookdetails.presentation.viewmodel

import androidx.lifecycle.SavedStateHandle
import com.quare.bibleplanner.core.books.domain.model.reference.ScripturePassage
import com.quare.bibleplanner.core.covers.domain.model.BookCoverState
import com.quare.bibleplanner.core.covers.presentation.model.BookCoverPresentationModel
import com.quare.bibleplanner.core.model.NavigationCommand
import com.quare.bibleplanner.core.model.book.BookDataModel
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.model.route.ReadNavRoute
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsEventNames
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsParams
import com.quare.bibleplanner.core.provider.room.db.AppDatabase
import com.quare.bibleplanner.feature.bookdetails.fixture.BookDetailsPage
import com.quare.bibleplanner.feature.bookdetails.fixture.FakeCoverSources
import com.quare.bibleplanner.feature.bookdetails.fixture.chapter
import com.quare.bibleplanner.feature.bookdetails.fixture.createInMemoryDatabase
import com.quare.bibleplanner.feature.bookdetails.fixture.finishedRuth
import com.quare.bibleplanner.feature.bookdetails.fixture.halfReadRuth
import com.quare.bibleplanner.feature.bookdetails.fixture.passage
import com.quare.bibleplanner.feature.bookdetails.fixture.ruthFinalePassage
import com.quare.bibleplanner.feature.bookdetails.fixture.ruthScenePassage
import com.quare.bibleplanner.feature.bookdetails.fixture.seenRuth
import com.quare.bibleplanner.feature.bookdetails.presentation.model.BookDetailsUiEvent
import com.quare.bibleplanner.feature.bookdetails.presentation.model.BookDetailsUiState
import com.quare.bibleplanner.feature.bookdetails.presentation.model.CoverPassageModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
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
internal class BookDetailsViewModelCoversTest {
    private val testDispatcher = StandardTestDispatcher()
    private lateinit var database: AppDatabase
    private lateinit var sources: FakeCoverSources
    private lateinit var page: BookDetailsPage

    private val ruth = BookDataModel(
        id = BookId.RUT,
        chapters = (1..4).map { number ->
            chapter(
                number = number,
                isRead = true,
            )
        },
        isRead = true,
        isFavorite = false,
    )

    private val finishedCover = BookCoverPresentationModel(
        readShare = 1f,
        isCheckVisible = true,
        isFinaleVisible = false,
    )

    private val seenCover = finishedCover.copy(isFinaleVisible = true)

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
    fun `GIVEN a flag not answered yet WHEN opening THEN shows the book without a cover`() = runTest(testDispatcher) {
        // Given
        prepareScenario(areCoversEnabled = null)

        // When
        val state = successState()

        // Then
        assertEquals(ruth.chapters, state.chapters)
        assertHasNoCover(state)
    }

    @Test
    fun `GIVEN the flag off WHEN opening THEN shows the book without a cover`() = runTest(testDispatcher) {
        // Given
        prepareScenario(areCoversEnabled = false)

        // When
        val state = successState()

        // Then
        assertEquals(ruth.chapters, state.chapters)
        assertHasNoCover(state)
    }

    @Test
    fun `GIVEN the page open without a cover WHEN the flag turns on THEN shows the cover and its passages`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(areCoversEnabled = false)

            // When
            sources.coversEnabled.value = true
            runCurrent()

            // Then
            assertEquals(finishedCover, successState().cover)
            assertTrue(successState().areCoverAnimationsEnabled)
            assertEquals(
                listOf(
                    CoverPassageModel(
                        reference = "3:15–17",
                        passage = ruthScenePassage,
                    ),
                ),
                successState().coverPassages,
            )
        }

    @Test
    fun `GIVEN the page open with its cover WHEN the flag turns off THEN keeps the book without the cover`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()

            // When
            sources.coversEnabled.value = false
            runCurrent()

            // Then
            assertEquals(ruth.chapters, successState().chapters)
            assertHasNoCover(successState())
        }

    @Test
    fun `GIVEN a book not stored yet WHEN it arrives after its cover THEN shows both`() = runTest(testDispatcher) {
        // Given
        prepareScenario(books = emptyList())

        // When
        page.repository.books.value = listOf(ruth)
        runCurrent()

        // Then
        assertEquals(finishedCover, successState().cover)
    }

    @Test
    fun `GIVEN the animations on WHEN the person switches them off THEN keeps the cover without animations`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()

            // When
            sources.animationsEnabled.value = false
            runCurrent()

            // Then
            assertFalse(successState().areCoverAnimationsEnabled)
            assertEquals(finishedCover, successState().cover)
        }

    @Test
    fun `GIVEN an expanded synopsis WHEN the cover changes THEN keeps the synopsis expanded`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            sendEvent(BookDetailsUiEvent.OnToggleSynopsisExpanded)

            // When
            sources.states.value = listOf(seenRuth)
            runCurrent()

            // Then
            assertEquals(seenCover, successState().cover)
            assertTrue(successState().isSynopsisExpanded)
        }

    @Test
    fun `GIVEN the unmark question showing WHEN the cover changes THEN keeps asking`() = runTest(testDispatcher) {
        // Given
        prepareScenario()
        sendEvent(BookDetailsUiEvent.OnToggleAllChapters)

        // When
        sources.states.value = listOf(seenRuth)
        runCurrent()

        // Then
        assertEquals(seenCover, successState().cover)
        assertTrue(successState().isConfirmingUnmarkAll)
    }

    @Test
    fun `GIVEN a cover with its passages WHEN the book changes THEN keeps them`() = runTest(testDispatcher) {
        // Given
        prepareScenario()
        val passagesBefore = successState().coverPassages

        // When
        page.repository.books.value = listOf(ruth.copy(isFavorite = true))
        runCurrent()

        // Then
        assertTrue(successState().isFavorite)
        assertEquals(finishedCover, successState().cover)
        assertTrue(successState().areCoverAnimationsEnabled)
        assertEquals(listOf("3:15–17"), passagesBefore.map(CoverPassageModel::reference))
        assertEquals(passagesBefore, successState().coverPassages)
    }

    @Test
    fun `GIVEN a cover with its passages WHEN toggling the synopsis THEN keeps them`() = runTest(testDispatcher) {
        // Given
        prepareScenario()
        val stateBefore = successState()

        // When
        sendEvent(BookDetailsUiEvent.OnToggleSynopsisExpanded)

        // Then
        assertEquals(finishedCover, stateBefore.cover)
        assertEquals(stateBefore.copy(isSynopsisExpanded = true), successState())
    }

    @Test
    fun `GIVEN the finale passage showing WHEN a chapter is unmarked THEN the passage leaves the page`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(
                states = listOf(seenRuth),
                passages = listOf(ruthScenePassage, ruthFinalePassage),
            )
            val referencesBefore = references()

            // When
            unmarkAChapter()

            // Then
            assertEquals(listOf("3:15–17", "4:17–22"), referencesBefore)
            assertEquals(listOf("3:15–17"), references())
        }

    @Test
    fun `GIVEN a passage of many verses WHEN tapping it THEN opens its chapter with all its verses and tracks it`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(passages = listOf(ruthScenePassage, ruthFinalePassage))

            // When
            sendEvent(BookDetailsUiEvent.OnCoverPassageClick(reference = "4:17–22"))

            // Then
            assertEquals(
                listOf<NavigationCommand>(
                    NavigationCommand.Navigate(
                        ReadNavRoute(
                            bookId = "RUT",
                            chapterNumber = 4,
                            isChapterRead = true,
                            isFromBookDetails = false,
                            targetVerseNumbers = listOf(17, 18, 19, 20, 21, 22),
                        ),
                    ),
                ),
                page.commands,
            )
            assertEquals(
                listOf(
                    AnalyticsEventNames.COVER_PASSAGE_OPENED to mapOf<String, Any>(
                        AnalyticsParams.BOOK_ID to "rut",
                        AnalyticsParams.REFERENCE to "4:17–22",
                    ),
                ),
                page.trackedEvents,
            )
        }

    @Test
    fun `GIVEN a passage of one verse in an unread chapter WHEN tapping it THEN opens it there as unread`() =
        runTest(testDispatcher) {
            // Given
            val singleVerse = passage(
                bookId = BookId.RUT,
                chapterNumber = 2,
                startVerse = 12,
                endVerse = null,
                isChapterRead = false,
            )
            prepareScenario(passages = listOf(singleVerse))

            // When
            sendEvent(BookDetailsUiEvent.OnCoverPassageClick(reference = "2:12"))

            // Then
            assertEquals(
                listOf<NavigationCommand>(
                    NavigationCommand.Navigate(
                        ReadNavRoute(
                            bookId = "RUT",
                            chapterNumber = 2,
                            isChapterRead = false,
                            isFromBookDetails = false,
                            targetVerseNumbers = listOf(12),
                        ),
                    ),
                ),
                page.commands,
            )
        }

    @Test
    fun `GIVEN a passage that just left the page WHEN tapping it THEN opens and tracks nothing`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(
                states = listOf(seenRuth),
                passages = listOf(ruthScenePassage, ruthFinalePassage),
            )
            unmarkAChapter()

            // When
            sendEvent(BookDetailsUiEvent.OnCoverPassageClick(reference = "4:17–22"))

            // Then
            assertTrue(page.commands.isEmpty())
            assertTrue(page.trackedEvents.isEmpty())
        }

    @Test
    fun `GIVEN the page still loading WHEN tapping a passage THEN opens and tracks nothing`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(books = emptyList())

            // When
            sendEvent(BookDetailsUiEvent.OnCoverPassageClick(reference = "3:15–17"))

            // Then
            assertEquals(BookDetailsUiState.Loading, page.viewModel.uiState.value)
            assertTrue(page.commands.isEmpty())
            assertTrue(page.trackedEvents.isEmpty())
        }

    private fun successState(): BookDetailsUiState.Success =
        assertIs<BookDetailsUiState.Success>(page.viewModel.uiState.value)

    private fun references(): List<String> = successState().coverPassages.map(CoverPassageModel::reference)

    private fun assertHasNoCover(state: BookDetailsUiState.Success) {
        assertNull(state.cover)
        assertFalse(state.areCoverAnimationsEnabled)
        assertTrue(state.coverPassages.isEmpty())
    }

    // The covers' use cases drop the finale and its passage as the book stops being finished.
    private fun TestScope.unmarkAChapter() {
        page.repository.books.value = listOf(
            ruth.copy(
                chapters = ruth.chapters.map { if (it.number == 1) it.copy(isRead = false) else it },
                isRead = false,
            ),
        )
        sources.states.value = listOf(halfReadRuth)
        sources.passages.value = listOf(ruthScenePassage)
        runCurrent()
    }

    private fun TestScope.sendEvent(event: BookDetailsUiEvent) {
        page.viewModel.onEvent(event)
        runCurrent()
    }

    private fun TestScope.prepareScenario(
        books: List<BookDataModel> = listOf(ruth),
        areCoversEnabled: Boolean? = true,
        states: List<BookCoverState> = listOf(finishedRuth),
        passages: List<ScripturePassage> = listOf(ruthScenePassage),
    ) {
        sources = FakeCoverSources(
            areCoversEnabled = areCoversEnabled,
            areAnimationsEnabled = true,
            states = states,
            passages = passages,
        )
        page = BookDetailsPage(
            scope = backgroundScope,
            database = database,
            bookId = BookId.RUT,
            books = books,
            savedStateHandle = SavedStateHandle(),
            covers = sources.createCovers(),
        )
        runCurrent()
    }
}
