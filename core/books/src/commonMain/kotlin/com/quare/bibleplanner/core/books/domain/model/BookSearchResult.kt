package com.quare.bibleplanner.core.books.domain.model

import com.quare.bibleplanner.core.model.book.BookId

// Why: correction is set only when nothing matched as typed, and the books are those of the closest name instead.
data class BookSearchResult(
    val bookIds: List<BookId>,
    val correction: BookSearchCorrection?,
)
