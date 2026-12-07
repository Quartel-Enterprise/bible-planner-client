package com.quare.bibleplanner.core.books.domain.model

import com.quare.bibleplanner.core.model.book.BookId

// Why: alternatives are the names just as close as bookId's, which the person may have meant instead.
data class BookSearchCorrection(
    val bookId: BookId,
    val alternatives: List<BookId>,
)
