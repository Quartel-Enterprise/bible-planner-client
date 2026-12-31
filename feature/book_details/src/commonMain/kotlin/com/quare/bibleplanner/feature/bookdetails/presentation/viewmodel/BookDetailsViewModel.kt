package com.quare.bibleplanner.feature.bookdetails.presentation.viewmodel

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import com.quare.bibleplanner.core.books.domain.model.reference.toReadNavRoute
import com.quare.bibleplanner.core.books.domain.repository.BooksRepository
import com.quare.bibleplanner.core.books.domain.usecase.GetBookByIdFlowUseCase
import com.quare.bibleplanner.core.books.domain.usecase.UpdateBookReadStatusUseCase
import com.quare.bibleplanner.core.books.presentation.mapper.BookGroupMapper
import com.quare.bibleplanner.core.covers.domain.finale.BookFinales
import com.quare.bibleplanner.core.covers.domain.model.BookFinaleSurface
import com.quare.bibleplanner.core.covers.presentation.finale.BookFinalePlayerFactory
import com.quare.bibleplanner.core.loginnudge.domain.usecase.RequestLoginNudgeIfNeeded
import com.quare.bibleplanner.core.model.Navigator
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.model.route.BookDetailsNavRoute
import com.quare.bibleplanner.core.model.route.ReadNavRoute
import com.quare.bibleplanner.core.presentation.TrackedViewModel
import com.quare.bibleplanner.core.presentation.bridge.FlowWatcher
import com.quare.bibleplanner.core.presentation.observe
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsEventNames
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsParams
import com.quare.bibleplanner.core.provider.analytics.domain.usecase.TrackEvent
import com.quare.bibleplanner.core.provider.platform.Platform
import com.quare.bibleplanner.feature.bookdetails.presentation.model.BookDetailsUiEvent
import com.quare.bibleplanner.feature.bookdetails.presentation.model.BookDetailsUiState
import com.quare.bibleplanner.feature.bookdetails.presentation.model.CoverPassageModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class BookDetailsViewModel internal constructor(
    private val booksRepository: BooksRepository,
    private val markBookRead: UpdateBookReadStatusUseCase,
    private val requestLoginNudgeIfNeeded: RequestLoginNudgeIfNeeded,
    private val navigator: Navigator,
    private val savedStateHandle: SavedStateHandle,
    private val bookFinales: BookFinales,
    val platform: Platform,
    route: BookDetailsNavRoute,
    bookGroupMapper: BookGroupMapper,
    trackEvent: TrackEvent,
    getBookByIdFlow: GetBookByIdFlowUseCase,
    covers: BookDetailsCovers,
    finalePlayerFactory: BookFinalePlayerFactory,
) : TrackedViewModel<BookDetailsUiEvent>(trackEvent) {
    private val bookId = BookId.valueOf(route.bookId)
    private val finalePlayer = finalePlayerFactory.create(
        bookId = bookId,
        surface = BookFinaleSurface.PAGE,
    )

    val uiState: StateFlow<BookDetailsUiState>
        field = MutableStateFlow<BookDetailsUiState>(BookDetailsUiState.Loading)

    // Why: SwiftUI can't collect a Flow; it observes the screen through this, built only when it asks for it.
    val stateWatcher: FlowWatcher<BookDetailsUiState> by lazy { FlowWatcher(uiState, viewModelScope) }

    private val successState get() = uiState.value as? BookDetailsUiState.Success

    // Why: the question is on screen, so it comes back with the screen after the system kills the process.
    private var isConfirmingUnmarkAllSaved: Boolean
        get() = savedStateHandle[CONFIRMING_UNMARK_ALL_KEY] ?: false
        set(value) {
            savedStateHandle[CONFIRMING_UNMARK_ALL_KEY] = value
        }

    init {
        observe(
            combine(
                flow = getBookByIdFlow(bookId),
                flow2 = covers.observeSources(route),
                // Why: only to draw the page again when the finale starts or ends, which finalePlayer tells.
                flow3 = finalePlayer.step,
            ) { fetchedBook, coverSources, _ -> fetchedBook to coverSources },
        ) { (fetchedBook, coverSources) ->
            val book = fetchedBook ?: return@observe
            val totalChapters = book.chapters.size
            val readChapters = book.chapters.count { it.isRead }
            val progress = if (totalChapters > 0) readChapters.toFloat() / totalChapters else 0f
            val readPercentage = if (totalChapters > 0) readChapters * PERCENT / totalChapters else 0
            val areAllChaptersRead = totalChapters > 0 && readChapters == totalChapters

            val bookGroup = bookGroupMapper.fromBookId(book.id)
            val coverModel = covers.createCover(
                book = book,
                sources = coverSources,
            )
            finalePlayer.update(
                finale = coverModel.finale,
                canPlay = coverSources?.canPlayFinale == true,
            )

            uiState.update { currentState ->
                val previous = currentState as? BookDetailsUiState.Success
                val isSynopsisExpanded = previous?.isSynopsisExpanded ?: false
                // Why: the first state after the process was killed has no previous one, so the saved answer stands.
                val wasConfirmingUnmarkAll = previous?.isConfirmingUnmarkAll ?: isConfirmingUnmarkAllSaved
                BookDetailsUiState.Success(
                    id = book.id,
                    chapters = book.chapters,
                    progress = progress,
                    readChaptersCount = readChapters,
                    totalChaptersCount = totalChapters,
                    readPercentage = readPercentage,
                    areAllChaptersRead = areAllChaptersRead,
                    isFavorite = book.isFavorite,
                    bookGroup = bookGroup,
                    isSynopsisExpanded = isSynopsisExpanded,
                    // Why: a sync can unmark a chapter while the question stands, and there is no finished book left.
                    isConfirmingUnmarkAll = areAllChaptersRead && wasConfirmingUnmarkAll,
                    cover = coverModel.cover,
                    areCoverAnimationsEnabled = coverModel.areAnimationsEnabled,
                    coverPassages = coverModel.passages,
                    isFinalePlaying = finalePlayer.isPlaying,
                )
            }
            isConfirmingUnmarkAllSaved = successState?.isConfirmingUnmarkAll == true
        }
    }

    override fun onCleared() {
        finalePlayer.onLeave()
        super.onCleared()
    }

    override fun handleEvent(event: BookDetailsUiEvent) {
        when (event) {
            BookDetailsUiEvent.OnBackClick -> navigator.navigateBack()

            BookDetailsUiEvent.OnToggleFavorite -> {
                successState?.let {
                    val isFavorite = !it.isFavorite
                    trackEvent(
                        name = AnalyticsEventNames.BOOK_FAVORITE_TOGGLED,
                        params = mapOf(
                            AnalyticsParams.BOOK_ID to bookId.name.lowercase(),
                            AnalyticsParams.IS_FAVORITE to isFavorite,
                            AnalyticsParams.SOURCE to SOURCE_BOOK_DETAILS,
                        ),
                    )
                    viewModelScope.launch {
                        booksRepository.updateBookFavoriteStatus(
                            bookId = bookId,
                            isFavorite = isFavorite,
                        )
                        requestLoginNudgeIfNeeded()
                    }
                }
            }

            BookDetailsUiEvent.OnToggleSynopsisExpanded -> {
                successState?.let {
                    val isExpanded = !it.isSynopsisExpanded
                    uiState.update { currentState ->
                        (currentState as? BookDetailsUiState.Success)?.copy(
                            isSynopsisExpanded = isExpanded,
                        ) ?: currentState
                    }
                    trackEvent(
                        name = AnalyticsEventNames.SYNOPSIS_TOGGLED,
                        params = mapOf(
                            AnalyticsParams.BOOK_ID to bookId.name.lowercase(),
                            AnalyticsParams.IS_EXPANDED to isExpanded,
                        ),
                    )
                }
            }

            BookDetailsUiEvent.OnToggleAllChapters -> {
                successState?.let {
                    // Why: a second tap before the question draws would report it shown twice.
                    if (it.isConfirmingUnmarkAll) return
                    if (it.areAllChaptersRead) {
                        setConfirmingUnmarkAll(true)
                        trackEvent(
                            name = AnalyticsEventNames.BOOK_UNMARK_ALL_CONFIRMATION_SHOWN,
                            params = mapOf(AnalyticsParams.BOOK_ID to bookId.name.lowercase()),
                        )
                    } else {
                        setAllChaptersRead(true)
                    }
                }
            }

            /*
             * Why: the screens that ask the question by themselves say which way they mean, so a tap on a state
             * that is behind (a sync just finished the book) never opens a question they cannot show.
             */
            BookDetailsUiEvent.OnMarkAllReadClick -> if (successState?.areAllChaptersRead == false) {
                setAllChaptersRead(true)
            }

            BookDetailsUiEvent.OnUnmarkAllConfirm -> {
                // Why: the book may have changed while the question stood, and only a finished book is unmarked.
                if (successState?.areAllChaptersRead == true) {
                    setConfirmingUnmarkAll(false)
                    setAllChaptersRead(false)
                }
            }

            BookDetailsUiEvent.OnUnmarkAllDismiss -> {
                // Why: closing the question after a confirm reports a dismissal too on some platforms.
                if (successState?.isConfirmingUnmarkAll == true) {
                    setConfirmingUnmarkAll(false)
                    trackEvent(
                        name = AnalyticsEventNames.BOOK_UNMARK_ALL_CONFIRMATION_DISMISSED,
                        params = mapOf(AnalyticsParams.BOOK_ID to bookId.name.lowercase()),
                    )
                }
            }

            // Why: a passage of the finale leaves the state when a chapter is unmarked, and then it opens nothing.
            is BookDetailsUiEvent.OnCoverPassageClick ->
                successState
                    ?.coverPassages
                    ?.find { it.reference == event.reference }
                    ?.let(::openCoverPassage)

            BookDetailsUiEvent.OnFinaleEnd -> finalePlayer.onEnd()

            BookDetailsUiEvent.OnCoverFail -> finalePlayer.onCoverFail()

            BookDetailsUiEvent.OnCoverClick -> if (finalePlayer.canReplay) {
                finalePlayer.replay()
                trackEvent(
                    name = AnalyticsEventNames.BOOK_FINALE_REPLAYED,
                    params = mapOf(
                        AnalyticsParams.BOOK_ID to bookId.name.lowercase(),
                        AnalyticsParams.SURFACE to BookFinaleSurface.PAGE.analyticsValue,
                    ),
                )
            }

            is BookDetailsUiEvent.OnChapterClick -> {
                successState?.let {
                    viewModelScope.launch {
                        navigator.navigate(
                            ReadNavRoute(
                                bookId = bookId.name,
                                chapterNumber = event.chapterNumber,
                                isChapterRead = it.chapters
                                    .find { chapterModel ->
                                        chapterModel.number == event.chapterNumber
                                    }?.isRead ?: return@launch,
                                isFromBookDetails = true,
                                targetVerseNumbers = emptyList(),
                            ),
                        )
                    }
                }
            }
        }
    }

    private fun openCoverPassage(coverPassage: CoverPassageModel) {
        trackEvent(
            name = AnalyticsEventNames.COVER_PASSAGE_OPENED,
            params = mapOf(
                AnalyticsParams.BOOK_ID to bookId.name.lowercase(),
                AnalyticsParams.REFERENCE to coverPassage.reference,
            ),
        )
        // Why: as a chapter opened from this page, so the reader goes on through the book and not through the plan.
        navigator.navigate(coverPassage.passage.toReadNavRoute(isFromBookDetails = true))
    }

    private fun setConfirmingUnmarkAll(isConfirming: Boolean) {
        isConfirmingUnmarkAllSaved = isConfirming
        uiState.update { currentState ->
            (currentState as? BookDetailsUiState.Success)?.copy(isConfirmingUnmarkAll = isConfirming) ?: currentState
        }
    }

    private fun setAllChaptersRead(isRead: Boolean) {
        trackEvent(
            name = AnalyticsEventNames.BOOK_READ_TOGGLED,
            params = mapOf(
                AnalyticsParams.BOOK_ID to bookId.name.lowercase(),
                AnalyticsParams.IS_READ to isRead,
            ),
        )
        if (isRead) finalePlayer.onFinishing()
        viewModelScope.launch {
            val finishedBooks = bookFinales.findFinishedBy {
                markBookRead(
                    bookId = bookId,
                    isRead = isRead,
                )
            }
            bookFinales.awaitOnPage(
                finishedBooks = finishedBooks,
                step = finalePlayer.step,
                onOver = requestLoginNudgeIfNeeded::invoke,
            )
        }
    }

    private companion object {
        const val SOURCE_BOOK_DETAILS = "book_details"
        const val PERCENT = 100
        const val CONFIRMING_UNMARK_ALL_KEY = "is_confirming_unmark_all"
    }
}
