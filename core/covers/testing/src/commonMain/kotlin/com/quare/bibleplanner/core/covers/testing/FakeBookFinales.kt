package com.quare.bibleplanner.core.covers.testing

import com.quare.bibleplanner.core.covers.domain.finale.BookFinales
import com.quare.bibleplanner.core.covers.presentation.finale.BookFinalePlayer
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.model.route.BookDetailsNavRoute
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update

/*
 * The books each mark finishes are set in booksFinishedByMark. presentationGate, when set, keeps presentLastOf and
 * awaitOnPage waiting until it completes, as a finale on screen does.
 */
class FakeBookFinales(
    areShown: Boolean = false,
) : BookFinales {
    override val areShown = MutableStateFlow(areShown)
    override var isPresenting = false
    override val settledBooks = MutableSharedFlow<BookId>(extraBufferCapacity = 8)
    val canPlay = MutableStateFlow(false)
    var booksFinishedByMark: List<BookId> = emptyList()
    var presentationGate: CompletableDeferred<Unit>? = null
    private val presented = MutableStateFlow(emptyList<List<BookId>>())
    val presentedBooks: List<List<BookId>> get() = presented.value
    val awaitedOnPage = mutableListOf<List<BookId>>()
    val preparedBooks = mutableListOf<BookId>()

    override suspend fun findFinishedBy(mark: suspend () -> Unit): List<BookId> {
        mark()
        return booksFinishedByMark
    }

    override suspend fun presentLastOf(finishedBooks: List<BookId>) {
        presented.update { books -> books + listOf(finishedBooks) }
        presentationGate?.await()
    }

    override suspend fun awaitOnPage(
        finishedBooks: List<BookId>,
        player: BookFinalePlayer,
    ) {
        awaitedOnPage += listOf(finishedBooks)
        presentationGate?.await()
    }

    suspend fun awaitPresented() {
        presented.first { books -> books.isNotEmpty() }
    }

    override suspend fun prepare(bookId: BookId) {
        preparedBooks += bookId
    }

    override fun observeCanPlayOn(page: BookDetailsNavRoute): Flow<Boolean> = canPlay
}
