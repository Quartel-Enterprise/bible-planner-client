package com.quare.bibleplanner.core.covers.domain.finale

import androidx.navigation3.runtime.NavKey
import com.quare.bibleplanner.core.books.domain.BookCompletionNotifier
import com.quare.bibleplanner.core.books.domain.usecase.GetBookByIdFlowUseCase
import com.quare.bibleplanner.core.covers.domain.model.BookFinaleState
import com.quare.bibleplanner.core.covers.domain.model.BookFinaleStep
import com.quare.bibleplanner.core.covers.domain.model.BookFinaleSupport
import com.quare.bibleplanner.core.covers.domain.model.CoverAnimation
import com.quare.bibleplanner.core.covers.domain.model.CoverKind
import com.quare.bibleplanner.core.covers.domain.usecase.ObserveBookCoverState
import com.quare.bibleplanner.core.covers.domain.usecase.ObserveCover
import com.quare.bibleplanner.core.covers.domain.usecase.ObserveCoversEnabled
import com.quare.bibleplanner.core.model.Navigator
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.model.navigation.AppBackStack
import com.quare.bibleplanner.core.model.navigation.awaitClosed
import com.quare.bibleplanner.core.model.route.BookDetailsNavRoute
import com.quare.bibleplanner.core.model.route.BookFinaleNavRoute
import com.quare.bibleplanner.core.model.route.ChapterStudyNavRoute
import com.quare.bibleplanner.core.model.route.VerseSelectionNavRoute
import com.quare.bibleplanner.core.utils.coroutines.ApplicationScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.mapNotNull
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

internal class BookFinalesImpl(
    private val bookCompletionNotifier: BookCompletionNotifier,
    private val observeBookCoverState: ObserveBookCoverState,
    private val observeCover: ObserveCover,
    private val getBookById: GetBookByIdFlowUseCase,
    private val appBackStack: AppBackStack,
    private val navigator: Navigator,
    support: BookFinaleSupport,
    observeCoversEnabled: ObserveCoversEnabled,
    applicationScope: ApplicationScope,
) : BookFinales {
    // Why: the day's sheet waits for this too, so a cover that doesn't come leaves the finale to the book's page.
    private val timeToGetReady: Duration = 3.seconds
    private val sheetMutex = Mutex()
    private val markMutex = Mutex()
    private val presentations = MutableStateFlow(0)

    override val areShown: StateFlow<Boolean> = if (support.isDrawn) {
        observeCoversEnabled().stateIn(
            scope = applicationScope,
            started = SharingStarted.Eagerly,
            initialValue = false,
        )
    } else {
        MutableStateFlow(false)
    }

    override val isPresenting: Boolean
        get() = presentations.value > 0

    override val settledBooks: SharedFlow<BookId>
        field = MutableSharedFlow<BookId>(extraBufferCapacity = PENDING_BOOKS)

    // Why: one mark at a time, or two quick taps would each take the book the other finished.
    override suspend fun findFinishedBy(mark: suspend () -> Unit): List<BookId> = markMutex.withLock {
        val finishedBefore = bookCompletionNotifier.finishedBooks.value.size
        mark()
        bookCompletionNotifier.finishedBooks.value.drop(finishedBefore)
    }

    override suspend fun presentLastOf(
        finishedBooks: List<BookId>,
        onOver: suspend () -> Unit,
    ) {
        present(
            finishedBooks = finishedBooks,
            onOver = onOver,
        ) { bookId, routesAtMark ->
            sheetMutex.withLock {
                if (isReady(bookId) && !hasMovedOn(routesAtMark)) {
                    val route = BookFinaleNavRoute(bookId.name)
                    navigator.navigate(route)
                    appBackStack.awaitClosed(route)
                }
            }
        }
    }

    override suspend fun awaitOnPage(
        finishedBooks: List<BookId>,
        step: StateFlow<BookFinaleStep>,
        onOver: suspend () -> Unit,
    ) {
        present(
            finishedBooks = finishedBooks,
            onOver = onOver,
        ) { _, _ ->
            withTimeoutOrNull(timeToGetReady) { step.first { it != BookFinaleStep.NOT_STARTED } }
            step.first { it != BookFinaleStep.PLAYING }
        }
    }

    override suspend fun prepare(bookId: BookId) {
        areShown.first { it }
        getBookById(bookId).filterNotNull().first { book ->
            book.chapters.count { chapter -> !chapter.isRead } in 1..CHAPTERS_LEFT_TO_PREPARE
        }
        awaitCover(bookId)
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    override fun observeCanPlayOn(page: BookDetailsNavRoute): Flow<Boolean> = areShown
        .flatMapLatest { areShown ->
            if (areShown) {
                combine(
                    flow = appBackStack.entries,
                    flow2 = observeWideCover(BookId.valueOf(page.bookId)),
                ) { routes, cover -> routes.lastOrNull() == page && cover != null }
            } else {
                flowOf(false)
            }
        }.onStart { emit(false) }
        .distinctUntilChanged()

    private suspend fun present(
        finishedBooks: List<BookId>,
        onOver: suspend () -> Unit,
        show: suspend (bookId: BookId, routesAtMark: List<NavKey>) -> Unit,
    ) {
        val bookId = finishedBooks.lastOrNull()
        if (bookId == null || !areShown.value) {
            onOver()
            return
        }
        val routesAtMark = appBackStack.entries.value
        presentations.update { it + 1 }
        try {
            show(bookId, routesAtMark)
        } finally {
            presentations.update { it - 1 }
            // Why: a screen that closes in the middle cancels this, and the book still has its review to ask for.
            settledBooks.tryEmit(bookId)
        }
        if (!hasMovedOn(routesAtMark)) onOver()
    }

    /*
     * Why: someone who opened another screen meanwhile is doing something else. The study beside the reader comes and
     * goes by itself, and a verse selection that closed leaves the person where they were.
     */
    private fun hasMovedOn(routesAtMark: List<NavKey>): Boolean {
        val screensAtMark = routesAtMark.filterNot { it.isBesideScreen }
        val screens = appBackStack.entries.value.filterNot { it.isBesideScreen }
        return screens.lastOrNull() != screensAtMark.lastOrNull()
    }

    private val NavKey.isBesideScreen: Boolean
        get() = this is VerseSelectionNavRoute || (this is ChapterStudyNavRoute && isCompanion)

    private suspend fun isReady(bookId: BookId): Boolean = withTimeoutOrNull(timeToGetReady) {
        val finale = observeBookCoverState(bookId)
            .mapNotNull { state -> state?.finale }
            .first { it != BookFinaleState.NOT_FINISHED }
        if (finale == BookFinaleState.SEEN) return@withTimeoutOrNull false
        awaitCover(bookId)
        true
    } ?: false

    private suspend fun awaitCover(bookId: BookId) {
        observeWideCover(bookId).filterNotNull().first()
    }

    private fun observeWideCover(bookId: BookId): Flow<CoverAnimation?> = observeCover(
        bookId = bookId,
        kind = CoverKind.BOOK_HEADER,
    )

    private companion object {
        const val PENDING_BOOKS = 8
        const val CHAPTERS_LEFT_TO_PREPARE = 2
    }
}
