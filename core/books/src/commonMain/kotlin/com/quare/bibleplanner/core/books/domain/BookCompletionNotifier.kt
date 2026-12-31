package com.quare.bibleplanner.core.books.domain

import com.quare.bibleplanner.core.model.book.BookId
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update

/*
 * Why: a book is finished from the reader, the plan, the day screen or its own page, and all of them mark it
 * here. The book_completed event also counts a book finished from a reminder's button, so it can't stand for this.
 */
class BookCompletionNotifier(
    private val ownReadingMarks: OwnReadingMarks,
) {
    val completedBooks: SharedFlow<BookId>
        field = MutableSharedFlow<BookId>(extraBufferCapacity = PENDING_COMPLETIONS)

    /*
     * Why: every book finished here since the app opened, in order. Unlike completedBooks, whose listeners run later, it
     * already has the books a mark finished when that mark returns.
     */
    val finishedBooks: StateFlow<List<BookId>>
        field = MutableStateFlow<List<BookId>>(emptyList())

    fun onBookCompleted(bookId: BookId) {
        if (!ownReadingMarks.hasJustMarked()) return
        finishedBooks.update { books -> books + bookId }
        completedBooks.tryEmit(bookId)
    }

    private companion object {
        const val PENDING_COMPLETIONS = 8
    }
}
