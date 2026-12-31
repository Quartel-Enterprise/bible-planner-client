package com.quare.bibleplanner.feature.bookfinale.presentation.viewmodel

import com.quare.bibleplanner.core.books.domain.repository.BooksRepository
import com.quare.bibleplanner.core.books.domain.usecase.GetBookByIdFlowUseCase
import com.quare.bibleplanner.core.books.testing.FakeBooksRepository
import com.quare.bibleplanner.core.covers.di.coversModule
import com.quare.bibleplanner.core.covers.domain.model.BookCoverVerses
import com.quare.bibleplanner.core.covers.domain.model.CoverVerses
import com.quare.bibleplanner.core.covers.domain.repository.BookFinaleRepository
import com.quare.bibleplanner.core.covers.domain.repository.CoverRepository
import com.quare.bibleplanner.core.covers.domain.usecase.ObserveCoverAnimationsEnabled
import com.quare.bibleplanner.core.covers.presentation.model.BookCoverPresentationModel
import com.quare.bibleplanner.core.covers.testing.FakeBookFinaleRepository
import com.quare.bibleplanner.core.covers.testing.FakeCoverRepository
import com.quare.bibleplanner.core.model.NavigationCommand
import com.quare.bibleplanner.core.model.Navigator
import com.quare.bibleplanner.core.model.book.BookChapterModel
import com.quare.bibleplanner.core.model.book.BookDataModel
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.model.route.BookFinaleNavRoute
import com.quare.bibleplanner.core.presentation.testing.ViewModelTestStore
import com.quare.bibleplanner.core.provider.analytics.domain.usecase.TrackEvent
import com.quare.bibleplanner.core.utils.coroutines.ApplicationScope
import com.quare.bibleplanner.feature.bookfinale.presentation.model.BookFinaleUiEvent
import com.quare.bibleplanner.feature.bookfinale.presentation.model.BookFinaleUiState
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.koin.dsl.koinApplication
import org.koin.dsl.module
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
internal class BookFinaleViewModelTest {
    private val testDispatcher = UnconfinedTestDispatcher()
    private val viewModelStore = ViewModelTestStore(testDispatcher)

    private lateinit var viewModel: BookFinaleViewModel
    private lateinit var booksRepository: FakeBooksRepository
    private lateinit var finaleRepository: GatedBookFinaleRepository
    private lateinit var coverRepository: FakeCoverRepository
    private lateinit var animationsEnabled: MutableStateFlow<Boolean?>
    private lateinit var states: List<BookFinaleUiState>
    private lateinit var commands: List<NavigationCommand>
    private lateinit var trackedEvents: MutableList<Pair<String, Map<String, Any>>>

    private val finishedRuth = finishedBook(
        id = BookId.RUT,
        chapterCount = 4,
    )

    // Invented verses: neither is what the real cover draws.
    private val verses = BookCoverVerses(
        scene = listOf(
            CoverVerses(
                chapterNumber = 3,
                startVerse = 15,
                endVerse = 17,
            ),
        ),
        finale = listOf(
            CoverVerses(
                chapterNumber = 4,
                startVerse = 1,
                endVerse = 2,
            ),
        ),
    )

    private val playingState = BookFinaleUiState.Loaded(
        bookId = BookId.RUT,
        cover = BookCoverPresentationModel(
            readShare = 1f,
            isCheckVisible = true,
            isFinaleVisible = false,
        ),
        initialReadShare = 0.75f,
        isFinalePlaying = true,
        areCoverAnimationsEnabled = true,
        coverPassages = listOf("3:15–17"),
    )

    private val seenState = playingState.copy(
        cover = playingState.cover.copy(isFinaleVisible = true),
        isFinalePlaying = false,
        coverPassages = listOf("3:15–17", "4:1–2"),
    )

    private val closeSheetCommand = NavigationCommand.NavigateBackFrom(BookFinaleNavRoute(BookId.RUT.name))

    private val shownEvent: Pair<String, Map<String, Any>> = "book_finale_shown" to mapOf(
        "book_id" to "rut",
        "surface" to "sheet",
        "reason" to "just_finished",
    )

    private val replayedEvent: Pair<String, Map<String, Any>> = "book_finale_replayed" to mapOf(
        "book_id" to "rut",
        "surface" to "sheet",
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
    fun `GIVEN a finale waiting to be seen WHEN opening THEN it plays at once over the unfinished picture`() =
        viewModelStore.runTest {
            // Given
            prepareScenario()

            // When
            val state = viewModel.uiState.value

            // Then
            assertEquals(playingState, state)
            assertEquals(listOf(shownEvent), trackedEvents)
        }

    @Test
    fun `GIVEN a book not answered yet WHEN it arrives THEN goes from loading to the finale playing`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(books = emptyList())
            val stateBefore = viewModel.uiState.value

            // When
            booksRepository.books.value = listOf(finishedRuth)

            // Then
            assertEquals(BookFinaleUiState.Loading, stateBefore)
            assertEquals(playingState, viewModel.uiState.value)
        }

    @Test
    fun `GIVEN the finales seen not answered yet WHEN they arrive THEN goes from loading to the finale playing`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(areSeenFinalesAnswered = false)
            val stateBefore = viewModel.uiState.value

            // When
            finaleRepository.seenFinalesGate.complete(Unit)

            // Then
            assertEquals(BookFinaleUiState.Loading, stateBefore)
            assertEquals(playingState, viewModel.uiState.value)
        }

    @Test
    fun `GIVEN the animations setting not answered yet WHEN it arrives THEN only then the finale starts`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(areAnimationsEnabled = null)
            val stateBefore = viewModel.uiState.value
            val eventsBefore = trackedEvents.toList()

            // When
            animationsEnabled.value = true

            // Then
            assertEquals(BookFinaleUiState.Loading, stateBefore)
            assertEquals(emptyList(), eventsBefore)
            assertEquals(playingState, viewModel.uiState.value)
        }

    @Test
    fun `GIVEN the animations switched off WHEN opening THEN tells it and still waits for the end`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(areAnimationsEnabled = false)

            // When
            val state = viewModel.uiState.value

            // Then
            assertEquals(playingState.copy(areCoverAnimationsEnabled = false), state)
        }

    @Test
    fun `GIVEN a book of one chapter WHEN opening THEN the color rises from nothing`() = viewModelStore.runTest {
        // Given
        val obadiah = finishedBook(
            id = BookId.OBA,
            chapterCount = 1,
        )
        prepareScenario(
            books = listOf(obadiah),
            bookId = BookId.OBA,
        )

        // When
        val state = loadedState()

        // Then
        assertEquals(0f, state.initialReadShare)
        assertEquals(1f, state.cover.readShare)
    }

    @Test
    fun `GIVEN a book without chapters WHEN opening THEN the color rises from nothing`() = viewModelStore.runTest {
        // Given
        prepareScenario(books = listOf(finishedRuth.copy(chapters = emptyList())))

        // When
        val state = loadedState()

        // Then
        assertEquals(0f, state.initialReadShare)
    }

    @Test
    fun `GIVEN passages that never answer WHEN opening THEN the finale plays without them`() = viewModelStore.runTest {
        // Given
        prepareScenario(areCoverVersesAnswered = false)

        // When
        val state = viewModel.uiState.value

        // Then
        assertEquals(playingState.copy(coverPassages = emptyList()), state)
    }

    @Test
    fun `GIVEN passages not downloaded yet WHEN they arrive THEN they join the finale playing`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(coverVerses = null)
            val stateBefore = viewModel.uiState.value

            // When
            coverRepository.verses.value = verses

            // Then
            assertEquals(playingState.copy(coverPassages = emptyList()), stateBefore)
            assertEquals(playingState, viewModel.uiState.value)
        }

    @Test
    fun `GIVEN a finale playing WHEN it ends THEN it is stored as seen and shown finished with its passages`() =
        viewModelStore.runTest {
            // Given
            prepareScenario()

            // When
            viewModel.onEvent(BookFinaleUiEvent.OnFinaleEnd)

            // Then
            assertEquals(seenState, viewModel.uiState.value)
            assertEquals(listOf(BookId.RUT to COMPLETED_AT), finaleRepository.marks)
            assertEquals(listOf(endedEvent(isEarly = false)), eventsAfterShown())
        }

    @Test
    fun `GIVEN a finale that ended WHEN it is not stored yet THEN keeps playing without giving the finale away`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(isMarkStoredAtOnce = false)

            // When
            viewModel.onEvent(BookFinaleUiEvent.OnFinaleEnd)

            // Then
            assertEquals(playingState, viewModel.uiState.value)
        }

    @Test
    fun `GIVEN a finale that ended WHEN it is stored as seen THEN no state is between playing and finished`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(isMarkStoredAtOnce = false)
            viewModel.onEvent(BookFinaleUiEvent.OnFinaleEnd)

            // When
            finaleRepository.markGate.complete(Unit)

            // Then
            assertEquals(seenState, viewModel.uiState.value)
            val loadedStates = states.filterIsInstance<BookFinaleUiState.Loaded>()
            assertTrue(loadedStates.all { state -> state.isFinalePlaying != state.cover.isFinaleVisible })
        }

    @Test
    fun `GIVEN a finale seen WHEN clicking the cover THEN it plays again and tracks the replay`() =
        viewModelStore.runTest {
            // Given
            prepareScenario()
            viewModel.onEvent(BookFinaleUiEvent.OnFinaleEnd)
            trackedEvents.clear()

            // When
            viewModel.onEvent(BookFinaleUiEvent.OnCoverClick)

            // Then
            assertEquals(seenState.copy(isFinalePlaying = true), viewModel.uiState.value)
            assertEquals(listOf(replayedEvent), trackedEvents)
        }

    @Test
    fun `GIVEN a finale playing again WHEN it ends THEN it is shown finished without counting as seen twice`() =
        viewModelStore.runTest {
            // Given
            prepareScenario()
            viewModel.onEvent(BookFinaleUiEvent.OnFinaleEnd)
            viewModel.onEvent(BookFinaleUiEvent.OnCoverClick)
            trackedEvents.clear()

            // When
            viewModel.onEvent(BookFinaleUiEvent.OnFinaleEnd)

            // Then
            assertEquals(seenState, viewModel.uiState.value)
            assertEquals(1, finaleRepository.marks.size)
            assertEquals(emptyList(), trackedEvents)
        }

    @Test
    fun `GIVEN a finale playing WHEN clicking the cover THEN nothing changes nor is tracked`() =
        viewModelStore.runTest {
            // Given
            prepareScenario()

            // When
            viewModel.onEvent(BookFinaleUiEvent.OnCoverClick)

            // Then
            assertEquals(playingState, viewModel.uiState.value)
            assertEquals(emptyList(), eventsAfterShown())
        }

    @Test
    fun `GIVEN a finale that ended and is not stored yet WHEN clicking the cover THEN nothing is replayed`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(isMarkStoredAtOnce = false)
            viewModel.onEvent(BookFinaleUiEvent.OnFinaleEnd)
            trackedEvents.clear()

            // When
            viewModel.onEvent(BookFinaleUiEvent.OnCoverClick)

            // Then
            assertEquals(playingState, viewModel.uiState.value)
            assertEquals(emptyList(), trackedEvents)
        }

    @Test
    fun `GIVEN the sheet still loading WHEN clicking the cover THEN nothing is replayed`() = viewModelStore.runTest {
        // Given
        prepareScenario(areAnimationsEnabled = null)

        // When
        viewModel.onEvent(BookFinaleUiEvent.OnCoverClick)

        // Then
        assertEquals(BookFinaleUiState.Loading, viewModel.uiState.value)
        assertEquals(emptyList(), trackedEvents)
    }

    @Test
    fun `GIVEN the sheet open WHEN clicking continue THEN closes its own route and tracks it`() =
        viewModelStore.runTest {
            // Given
            prepareScenario()

            // When
            viewModel.onEvent(BookFinaleUiEvent.OnContinueClick)

            // Then
            assertEquals(listOf(closeSheetCommand), commands)
            assertEquals(CONTINUE_CLICKED_EVENT to emptyMap<String, Any>(), eventsAfterShown().first())
        }

    @Test
    fun `GIVEN the sheet open WHEN dismissing it THEN closes its own route and tracks it`() = viewModelStore.runTest {
        // Given
        prepareScenario()

        // When
        viewModel.onEvent(BookFinaleUiEvent.OnDismiss)

        // Then
        assertEquals(listOf(closeSheetCommand), commands)
        assertEquals(DISMISSED_EVENT to emptyMap<String, Any>(), eventsAfterShown().first())
    }

    @Test
    fun `GIVEN continue clicked WHEN the sheet reports its close and its drawing ends THEN only the click counts`() =
        viewModelStore.runTest {
            // Given
            prepareScenario()
            viewModel.onEvent(BookFinaleUiEvent.OnContinueClick)

            // When
            viewModel.onEvent(BookFinaleUiEvent.OnDismiss)
            viewModel.onEvent(BookFinaleUiEvent.OnFinaleEnd)

            // Then
            assertEquals(listOf(closeSheetCommand), commands)
            assertEquals(
                listOf(
                    CONTINUE_CLICKED_EVENT to emptyMap(),
                    "book_finale_ended" to mapOf<String, Any>(
                        "book_id" to "rut",
                        "surface" to "sheet",
                        "is_early" to true,
                    ),
                ),
                eventsAfterShown(),
            )
        }

    @Test
    fun `GIVEN a finale playing WHEN the sheet is gone THEN it counts as seen and is tracked as early`() =
        viewModelStore.runTest {
            // Given
            prepareScenario()

            // When
            viewModelStore.clear()

            // Then
            assertEquals(listOf(BookId.RUT to COMPLETED_AT), finaleRepository.marks)
            assertEquals(listOf(endedEvent(isEarly = true)), eventsAfterShown())
        }

    @Test
    fun `GIVEN a cover that could not be drawn WHEN dismissing the sheet THEN the finale stays unseen`() =
        viewModelStore.runTest {
            // Given
            prepareScenario()
            viewModel.onEvent(BookFinaleUiEvent.OnCoverFail)

            // When
            viewModel.onEvent(BookFinaleUiEvent.OnDismiss)

            // Then
            assertEquals(listOf<NavigationCommand>(closeSheetCommand), commands)
            assertEquals(emptyList(), finaleRepository.marks)
        }

    @Test
    fun `GIVEN a finale that ended WHEN the sheet is gone THEN nothing more is marked nor tracked`() =
        viewModelStore.runTest {
            // Given
            prepareScenario()
            viewModel.onEvent(BookFinaleUiEvent.OnFinaleEnd)

            // When
            viewModelStore.clear()

            // Then
            assertEquals(listOf(BookId.RUT to COMPLETED_AT), finaleRepository.marks)
            assertEquals(listOf(endedEvent(isEarly = false)), eventsAfterShown())
        }

    @Test
    fun `GIVEN the sheet still loading WHEN it is gone THEN the finale stays unseen`() = viewModelStore.runTest {
        // Given
        prepareScenario(areAnimationsEnabled = null)

        // When
        viewModelStore.clear()

        // Then
        assertEquals(emptyList(), finaleRepository.marks)
        assertEquals(emptyList(), trackedEvents)
    }

    @Test
    fun `GIVEN a finale already seen WHEN the sheet is restored THEN shows it finished without ever playing`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(seenCompletions = mapOf(BookId.RUT to COMPLETED_AT))

            // When
            val state = viewModel.uiState.value

            // Then
            assertEquals(seenState, state)
            assertFalse(states.any { it is BookFinaleUiState.Loaded && it.isFinalePlaying })
            assertEquals(emptyList(), trackedEvents)
        }

    private fun endedEvent(isEarly: Boolean): Pair<String, Map<String, Any>> = "book_finale_ended" to mapOf(
        "book_id" to "rut",
        "surface" to "sheet",
        "is_early" to isEarly,
    )

    private fun eventsAfterShown(): List<Pair<String, Map<String, Any>>> = trackedEvents.drop(1)

    private fun loadedState(): BookFinaleUiState.Loaded = assertIs(viewModel.uiState.value)

    private fun finishedBook(
        id: BookId,
        chapterCount: Int,
    ): BookDataModel = BookDataModel(
        id = id,
        chapters = List(chapterCount) { index ->
            BookChapterModel(
                number = index + 1,
                verses = emptyList(),
                isRead = true,
                readUpdatedAt = COMPLETED_AT - index,
            )
        },
        isRead = true,
        isFavorite = false,
    )

    // A null animations setting hasn't answered yet. The rules of core/covers are the real ones.
    private fun TestScope.prepareScenario(
        books: List<BookDataModel> = listOf(finishedRuth),
        bookId: BookId = BookId.RUT,
        seenCompletions: Map<BookId, Long> = emptyMap(),
        coverVerses: BookCoverVerses? = verses,
        areCoverVersesAnswered: Boolean = true,
        areAnimationsEnabled: Boolean? = true,
        areSeenFinalesAnswered: Boolean = true,
        isMarkStoredAtOnce: Boolean = true,
    ) {
        booksRepository = FakeBooksRepository(books)
        finaleRepository = GatedBookFinaleRepository(
            FakeBookFinaleRepository().also { it.seenCompletions.value = seenCompletions },
        )
        if (areSeenFinalesAnswered) finaleRepository.seenFinalesGate.complete(Unit)
        if (isMarkStoredAtOnce) finaleRepository.markGate.complete(Unit)
        coverRepository = FakeCoverRepository().also { it.verses.value = coverVerses }
        animationsEnabled = MutableStateFlow(areAnimationsEnabled)
        trackedEvents = mutableListOf()
        val trackEvent = TrackEvent { name, params -> trackedEvents += name to params }
        val navigator = Navigator()
        commands = mutableListOf<NavigationCommand>().also { collected ->
            backgroundScope.launch { navigator.commands.collect { collected += it } }
        }
        val fakesModule = module {
            single<BooksRepository> { booksRepository }
            single<BookFinaleRepository> { finaleRepository }
            single<CoverRepository> {
                if (areCoverVersesAnswered) {
                    coverRepository
                } else {
                    object : CoverRepository by coverRepository {
                        override fun observeVerses(bookId: BookId): Flow<BookCoverVerses?> =
                            flow { awaitCancellation() }
                    }
                }
            }
            single<ObserveCoverAnimationsEnabled> {
                ObserveCoverAnimationsEnabled { animationsEnabled.filterNotNull() }
            }
            single { ApplicationScope(backgroundScope) }
            single { trackEvent }
        }
        val koin = koinApplication { modules(coversModule, fakesModule) }.koin
        viewModel = viewModelStore.create(BookFinaleViewModel::class) {
            BookFinaleViewModel(
                route = BookFinaleNavRoute(bookId.name),
                navigator = navigator,
                getBookById = GetBookByIdFlowUseCase(booksRepository),
                observeBookCoverState = koin.get(),
                observeCoverPassages = koin.get(),
                observeCoverAnimationsEnabled = koin.get(),
                finalePlayerFactory = koin.get(),
                trackEvent = trackEvent,
            )
        }
        states = mutableListOf<BookFinaleUiState>().also { collected ->
            backgroundScope.launch { viewModel.uiState.collect { collected += it } }
        }
    }

    private companion object {
        const val COMPLETED_AT = 1_000L
        const val CONTINUE_CLICKED_EVENT = "book_finale_continue_clicked"
        const val DISMISSED_EVENT = "book_finale_dismissed"
    }
}

/*
 * The device's storage of the finales seen, which answers and stores only once each gate completes. Every mark is
 * recorded when it is asked for.
 */
private class GatedBookFinaleRepository(
    private val delegate: FakeBookFinaleRepository,
) : BookFinaleRepository {
    val seenFinalesGate = CompletableDeferred<Unit>()
    val markGate = CompletableDeferred<Unit>()
    val marks = mutableListOf<Pair<BookId, Long>>()

    override fun observeSeenCompletions(): Flow<Map<BookId, Long>> = flow {
        seenFinalesGate.await()
        emitAll(delegate.observeSeenCompletions())
    }

    override suspend fun markSeen(
        bookId: BookId,
        completedAt: Long,
    ) {
        marks += bookId to completedAt
        markGate.await()
        delegate.markSeen(
            bookId = bookId,
            completedAt = completedAt,
        )
    }
}
