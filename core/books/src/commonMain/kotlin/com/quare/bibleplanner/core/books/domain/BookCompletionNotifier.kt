package com.quare.bibleplanner.core.books.domain

import com.quare.bibleplanner.core.model.book.BookId
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow

// Why: a book is finished from the reader, the plan, the day screen or its own page, and all of them mark it here.
class BookCompletionNotifier {
    val completedBooks: SharedFlow<BookId>
        field = MutableSharedFlow<BookId>(extraBufferCapacity = PENDING_COMPLETIONS)

    fun onBookCompleted(bookId: BookId) {
        completedBooks.tryEmit(bookId)
    }

    private companion object {
        const val PENDING_COMPLETIONS = 8
    }
}
