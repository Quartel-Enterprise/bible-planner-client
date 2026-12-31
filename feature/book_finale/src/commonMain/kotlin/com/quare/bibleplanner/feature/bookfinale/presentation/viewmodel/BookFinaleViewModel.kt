package com.quare.bibleplanner.feature.bookfinale.presentation.viewmodel

import androidx.lifecycle.viewModelScope
import com.quare.bibleplanner.core.books.domain.model.reference.toReference
import com.quare.bibleplanner.core.books.domain.usecase.GetBookByIdFlowUseCase
import com.quare.bibleplanner.core.covers.domain.model.BookFinaleSurface
import com.quare.bibleplanner.core.covers.domain.usecase.ObserveBookCoverState
import com.quare.bibleplanner.core.covers.domain.usecase.ObserveCoverAnimationsEnabled
import com.quare.bibleplanner.core.covers.domain.usecase.ObserveCoverPassages
import com.quare.bibleplanner.core.covers.presentation.finale.BookFinalePlayerFactory
import com.quare.bibleplanner.core.covers.presentation.mapper.toPresentationModel
import com.quare.bibleplanner.core.model.Navigator
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.model.route.BookFinaleNavRoute
import com.quare.bibleplanner.core.presentation.TrackedViewModel
import com.quare.bibleplanner.core.presentation.bridge.FlowWatcher
import com.quare.bibleplanner.core.presentation.observe
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsEventNames
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsParams
import com.quare.bibleplanner.core.provider.analytics.domain.usecase.TrackEvent
import com.quare.bibleplanner.feature.bookfinale.presentation.model.BookFinaleUiEvent
import com.quare.bibleplanner.feature.bookfinale.presentation.model.BookFinaleUiState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.take

class BookFinaleViewModel internal constructor(
    private val route: BookFinaleNavRoute,
    private val navigator: Navigator,
    getBookById: GetBookByIdFlowUseCase,
    observeBookCoverState: ObserveBookCoverState,
    observeCoverPassages: ObserveCoverPassages,
    observeCoverAnimationsEnabled: ObserveCoverAnimationsEnabled,
    finalePlayerFactory: BookFinalePlayerFactory,
    trackEvent: TrackEvent,
) : TrackedViewModel<BookFinaleUiEvent>(trackEvent) {
    private val bookId = BookId.valueOf(route.bookId)
    private val finalePlayer = finalePlayerFactory.create(
        bookId = bookId,
        surface = BookFinaleSurface.SHEET,
    )

    private var hasClosed = false

    val uiState: StateFlow<BookFinaleUiState>
        field = MutableStateFlow<BookFinaleUiState>(BookFinaleUiState.Loading)

    // Why: SwiftUI can't collect a Flow; it observes the sheet through this, built only when it asks for it.
    val stateWatcher: FlowWatcher<BookFinaleUiState> by lazy { FlowWatcher(uiState, viewModelScope) }

    init {
        observe(
            combine(
                observeBookCoverState(bookId).filterNotNull(),
                getBookById(bookId).filterNotNull().take(1).map { book ->
                    getShareBeforeLastChapter(book.chapters.size)
                },
                observeCoverPassages(bookId).onStart { emit(emptyList()) },
                // Why: waited for, since a finale drawn as if the animations were off would end at once.
                observeCoverAnimationsEnabled(),
                // Why: only to draw the sheet again when the finale starts or ends, which finalePlayer tells.
                finalePlayer.step,
            ) { state, initialReadShare, passages, areAnimationsEnabled, _ ->
                state to BookFinaleUiState.Loaded(
                    bookId = bookId,
                    cover = state.toPresentationModel(),
                    initialReadShare = initialReadShare,
                    isFinalePlaying = false,
                    areCoverAnimationsEnabled = areAnimationsEnabled,
                    coverPassages = passages.map { passage -> passage.toReference() },
                )
            },
        ) { (state, loaded) ->
            finalePlayer.update(
                finale = state.finale,
                canPlay = true,
            )
            uiState.value = loaded.copy(isFinalePlaying = finalePlayer.isPlaying)
        }
    }

    override fun onCleared() {
        finalePlayer.onLeave()
        super.onCleared()
    }

    override fun handleEvent(event: BookFinaleUiEvent) {
        when (event) {
            BookFinaleUiEvent.OnFinaleEnd -> finalePlayer.onEnd()

            BookFinaleUiEvent.OnCoverFail -> finalePlayer.onCoverFail()

            BookFinaleUiEvent.OnCoverClick -> if (finalePlayer.canReplay) {
                finalePlayer.replay()
                trackEvent(
                    name = AnalyticsEventNames.BOOK_FINALE_REPLAYED,
                    params = mapOf(
                        AnalyticsParams.BOOK_ID to bookId.name.lowercase(),
                        AnalyticsParams.SURFACE to BookFinaleSurface.SHEET.analyticsValue,
                    ),
                )
            }

            BookFinaleUiEvent.OnContinueClick -> close(AnalyticsEventNames.BOOK_FINALE_CONTINUE_CLICKED)

            BookFinaleUiEvent.OnDismiss -> close(AnalyticsEventNames.BOOK_FINALE_DISMISSED)
        }
    }

    // Why: a sheet can report its close twice (the button and then its own dismissal), and only the first one counts.
    private fun close(eventName: String) {
        if (hasClosed) return
        hasClosed = true
        trackEvent(
            name = eventName,
            params = emptyMap(),
        )
        // Why: the drawing goes on while the sheet animates out, and must not reach its end there.
        finalePlayer.onLeave()
        navigator.navigateBackFrom(route)
    }

    private fun getShareBeforeLastChapter(chapterCount: Int): Float =
        if (chapterCount > 0) (chapterCount - 1f) / chapterCount else 0f
}
