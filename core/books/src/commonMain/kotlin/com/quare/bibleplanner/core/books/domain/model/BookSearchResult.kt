package com.quare.bibleplanner.core.books.domain.model

import com.quare.bibleplanner.core.model.book.BookId

/*
 * Why: correction is set only when nothing matched as typed, and the books are those of the closest name instead.
 * searchedText is the query as the search compared it, so a highlight marks what the search actually matched.
 */
data class BookSearchResult(
    val bookIds: List<BookId>,
    val correction: BookSearchCorrection?,
    val searchedText: String,
)
