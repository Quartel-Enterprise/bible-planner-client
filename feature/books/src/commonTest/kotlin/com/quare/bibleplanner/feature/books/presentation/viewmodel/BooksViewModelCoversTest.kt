package com.quare.bibleplanner.feature.books.presentation.viewmodel

import com.quare.bibleplanner.core.books.domain.model.SelectedBibleTextSourceModel
import com.quare.bibleplanner.core.books.domain.repository.BooksRepository
import com.quare.bibleplanner.core.books.domain.usecase.FindScripturePassagesUseCase
import com.quare.bibleplanner.core.books.domain.usecase.ObserveBooksScreenPreferencesUseCase
import com.quare.bibleplanner.core.books.domain.usecase.ToggleBookFavoriteUseCase
import com.quare.bibleplanner.core.books.presentation.mapper.BookGroupMapper
import com.quare.bibleplanner.core.books.presentation.search.BookNameSearch
import com.quare.bibleplanner.core.books.presentation.search.BookSearch
import com.quare.bibleplanner.core.books.testing.FakeBooksRepository
import com.quare.bibleplanner.core.model.Navigator
import com.quare.bibleplanner.core.model.book.BookDataModel
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.provider.language.domain.usecase.GetAppLanguageFlow
import com.quare.bibleplanner.core.search.domain.usecase.impl.MatchNamesUseCase
import com.quare.bibleplanner.core.utils.locale.Language
import com.quare.bibleplanner.feature.books.fixture.FakeBookFinaleRepository
import com.quare.bibleplanner.feature.books.fixture.coverBook
import com.quare.bibleplanner.feature.books.fixture.getTestBookCoverState
import com.quare.bibleplanner.feature.books.presentation.mapper.BookCategorizationMapper
import com.quare.bibleplanner.feature.books.presentation.mapper.BookPresentationMapper
import com.quare.bibleplanner.feature.books.presentation.model.BookCoverPresentationModel
import com.quare.bibleplanner.feature.books.presentation.model.BookFilterType
import com.quare.bibleplanner.feature.books.presentation.model.BookPresentationModel
import com.quare.bibleplanner.feature.books.presentation.model.BooksUiEvent
import com.quare.bibleplanner.feature.books.presentation.model.BooksUiState
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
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
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
internal class BooksViewModelCoversTest {
    private val testDispatcher = StandardTestDispatcher()
    private lateinit var viewModel: BooksViewModel
    private lateinit var repository: FakeBooksRepository
    private lateinit var finaleRepository: FakeBookFinaleRepository
    private lateinit var coversEnabled: MutableSharedFlow<Boolean>
    private lateinit var animationsEnabled: MutableSharedFlow<Boolean>

    private val genesis = coverBook(
        id = BookId.GEN,
        chaptersReadAt = listOf(10L, 20L),
    )
    private val exodus = coverBook(
        id = BookId.EXO,
        chaptersReadAt = listOf(10L, null),
        isFavorite = true,
    )
    private val names = mapOf(
        BookId.GEN to "Genesis",
        BookId.EXO to "Exodus",
    )
    private val genesisCover = BookCoverPresentationModel(
        readShare = 1f,
        isCheckVisible = true,
        isFinaleVisible = false,
    )
    private val exodusCover = BookCoverPresentationModel(
        readShare = 0.5f,
        isCheckVisible = false,
        isFinaleVisible = false,
    )
    private val allCovers = mapOf(
        BookId.GEN to genesisCover,
        BookId.EXO to exodusCover,
    )
    private val noCovers = mapOf(
        BookId.GEN to null,
        BookId.EXO to null,
    )

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `GIVEN a flag that never answers WHEN opening THEN shows the books without covers`() = runTest(testDispatcher) {
        // Given
        prepareScenario(areCoversEnabled = null)

        // When
        runCurrent()

        // Then
        val state = successState()
        assertEquals(noCovers, state.books.toCovers())
        assertFalse(state.areCoverAnimationsEnabled)
    }

    @Test
    fun `GIVEN an animations preference that never answers WHEN opening THEN shows the books anyway`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(areAnimationsEnabled = null)

            // When
            runCurrent()

            // Then
            assertEquals(listOf(BookId.GEN, BookId.EXO), successState().books.map { it.id })
        }

    @Test
    fun `GIVEN the flag off WHEN opening THEN has no covers and no animations`() = runTest(testDispatcher) {
        // Given
        prepareScenario(areCoversEnabled = false)

        // When
        runCurrent()

        // Then
        val state = successState()
        assertEquals(noCovers, state.books.toCovers())
        assertFalse(state.areCoverAnimationsEnabled)
    }

    @Test
    fun `GIVEN the flag on WHEN opening THEN every list has the covers`() = runTest(testDispatcher) {
        // Given
        prepareScenario()

        // When
        runCurrent()

        // Then
        val state = successState()
        assertEquals(allCovers, state.books.toCovers())
        assertEquals(allCovers, state.filteredBooks.toCovers())
        assertEquals(allCovers, state.visibleGroups.flatMap { it.books }.toCovers())
        assertTrue(state.areCoverAnimationsEnabled)
    }

    @Test
    fun `GIVEN the flag on WHEN searching THEN the results have their covers`() = runTest(testDispatcher) {
        // Given
        prepareScenario()
        runCurrent()

        // When
        viewModel.onEvent(BooksUiEvent.OnSearchQueryChange("Gene"))
        runCurrent()

        // Then
        val state = successState()
        assertEquals(mapOf(BookId.GEN to genesisCover), state.filteredBooks.toCovers())
        assertEquals(mapOf(BookId.GEN to genesisCover), state.visibleGroups.flatMap { it.books }.toCovers())
    }

    @Test
    fun `GIVEN the flag on WHEN filtering by favorites THEN they have their covers`() = runTest(testDispatcher) {
        // Given
        prepareScenario()
        runCurrent()

        // When
        viewModel.onEvent(BooksUiEvent.OnToggleFilter(BookFilterType.Favorites))
        runCurrent()

        // Then
        assertEquals(mapOf(BookId.EXO to exodusCover), successState().filteredBooks.toCovers())
    }

    @Test
    fun `GIVEN a search without covers WHEN the flag turns on THEN adds them and keeps the search`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(areCoversEnabled = null)
            runCurrent()
            viewModel.onEvent(BooksUiEvent.OnSearchQueryChange("Gene"))
            runCurrent()

            // When
            coversEnabled.emit(true)
            runCurrent()

            // Then
            val state = successState()
            assertEquals("Gene", state.searchQuery)
            assertEquals(mapOf(BookId.GEN to genesisCover), state.filteredBooks.toCovers())
            assertTrue(state.areCoverAnimationsEnabled)
        }

    @Test
    fun `GIVEN the covers shown WHEN the flag turns off THEN removes them and the animations`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            runCurrent()

            // When
            coversEnabled.emit(false)
            runCurrent()

            // Then
            val state = successState()
            assertEquals(noCovers, state.filteredBooks.toCovers())
            assertFalse(state.areCoverAnimationsEnabled)
        }

    @Test
    fun `GIVEN a finished book WHEN its finale is seen on another device THEN the open list shows it`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            runCurrent()

            // When
            finaleRepository.seenCompletions.value = mapOf(BookId.GEN to 20L)
            runCurrent()

            // Then
            assertEquals(
                mapOf(
                    BookId.GEN to genesisCover.copy(isFinaleVisible = true),
                    BookId.EXO to exodusCover,
                ),
                successState().filteredBooks.toCovers(),
            )
        }

    @Test
    fun `GIVEN a finale seen WHEN a chapter is unmarked THEN its check and finale go away`() = runTest(testDispatcher) {
        // Given
        prepareScenario()
        finaleRepository.seenCompletions.value = mapOf(BookId.GEN to 20L)
        runCurrent()

        // When
        repository.books.value = listOf(
            coverBook(
                id = BookId.GEN,
                chaptersReadAt = listOf(10L, null),
            ),
        )
        runCurrent()

        // Then
        assertEquals(
            mapOf(
                BookId.GEN to BookCoverPresentationModel(
                    readShare = 0.5f,
                    isCheckVisible = false,
                    isFinaleVisible = false,
                ),
            ),
            successState().filteredBooks.toCovers(),
        )
    }

    @Test
    fun `GIVEN the animations on WHEN the person turns them off THEN the open list follows`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            runCurrent()

            // When
            animationsEnabled.emit(false)
            runCurrent()

            // Then
            val state = successState()
            assertFalse(state.areCoverAnimationsEnabled)
            assertEquals(allCovers, state.books.toCovers())
        }

    @Test
    fun `GIVEN the books still loading WHEN the covers change THEN keeps loading`() = runTest(testDispatcher) {
        // Given
        prepareScenario(
            areCoversEnabled = null,
            booksFlow = MutableSharedFlow(),
        )
        runCurrent()

        // When
        coversEnabled.emit(true)
        runCurrent()

        // Then
        assertEquals(BooksUiState.Loading, viewModel.uiState.value)
    }

    @Test
    fun `GIVEN the names still loading WHEN the covers change THEN keeps loading`() = runTest(testDispatcher) {
        // Given
        prepareScenario(
            areCoversEnabled = null,
            loadBookNames = { CompletableDeferred<Map<BookId, String>>().await() },
        )
        runCurrent()

        // When
        coversEnabled.emit(true)
        runCurrent()

        // Then
        assertEquals(BooksUiState.Loading, viewModel.uiState.value)
    }

    @Test
    fun `GIVEN covers that came before the names WHEN the names load THEN shows the books with covers`() =
        runTest(testDispatcher) {
            // Given
            val loadedNames = CompletableDeferred<Map<BookId, String>>()
            prepareScenario(loadBookNames = { loadedNames.await() })
            runCurrent()

            // When
            loadedNames.complete(names)
            runCurrent()

            // Then
            val state = successState()
            assertEquals(listOf("Genesis", "Exodus"), state.books.map { it.name })
            assertEquals(allCovers, state.books.toCovers())
            assertTrue(state.areCoverAnimationsEnabled)
        }

    private fun successState(): BooksUiState.Success = assertIs<BooksUiState.Success>(viewModel.uiState.value)

    private fun List<BookPresentationModel>.toCovers(): Map<BookId, BookCoverPresentationModel?> =
        associate { book -> book.id to book.cover }

    // The ViewModel starts observing right away, but nothing runs until the test's first runCurrent.
    private fun prepareScenario(
        areCoversEnabled: Boolean? = true,
        areAnimationsEnabled: Boolean? = true,
        loadBookNames: LoadBookNames = LoadBookNames { names },
        booksFlow: Flow<List<BookDataModel>>? = null,
    ) {
        coversEnabled = MutableSharedFlow(replay = 1)
        areCoversEnabled?.let(coversEnabled::tryEmit)
        animationsEnabled = MutableSharedFlow(replay = 1)
        areAnimationsEnabled?.let(animationsEnabled::tryEmit)
        finaleRepository = FakeBookFinaleRepository()
        repository = FakeBooksRepository(listOf(genesis, exodus))
        val booksRepository = object : BooksRepository by repository {
            override fun getBooksFlow(): Flow<List<BookDataModel>> = booksFlow ?: repository.books
        }
        val bookGroupMapper = BookGroupMapper()
        viewModel = BooksViewModel(
            booksRepository = booksRepository,
            toggleBookFavorite = ToggleBookFavoriteUseCase(booksRepository),
            bookGroupMapper = bookGroupMapper,
            bookCategorizationMapper = BookCategorizationMapper(bookGroupMapper),
            requestLoginNudgeIfNeeded = {},
            navigator = Navigator(),
            loadBookNames = loadBookNames,
            bookSearch = BookSearch(
                nameSearch = BookNameSearch(MatchNamesUseCase()),
                findScripturePassages = FindScripturePassagesUseCase(),
            ),
            bookReferenceSearcher = BookReferenceSearcher(getChapterVerseTexts = { emptyMap() }),
            bookPresentationMapper = BookPresentationMapper(),
            voiceSearch = BooksVoiceSearch(
                booksRepository = booksRepository,
                trackEvent = { _, _ -> },
            ),
            covers = BooksCovers(
                observeCoversEnabled = { coversEnabled },
                observeCoverAnimationsEnabled = { animationsEnabled },
                finaleRepository = finaleRepository,
                getBookCoverState = ::getTestBookCoverState,
            ),
            trackEvent = { _, _ -> },
            observeBooksScreenPreferences = ObserveBooksScreenPreferencesUseCase(booksRepository),
            getAppLanguageFlow = GetAppLanguageFlow { flowOf(Language.ENGLISH) },
            observeSelectedBibleTextSource = {
                flowOf(
                    SelectedBibleTextSourceModel(
                        versionId = "ARA",
                        isDownloaded = true,
                    ),
                )
            },
        )
    }
}
