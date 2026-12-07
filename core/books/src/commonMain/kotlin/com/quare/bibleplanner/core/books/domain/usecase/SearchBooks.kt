package com.quare.bibleplanner.core.books.domain.usecase

import com.quare.bibleplanner.core.books.domain.model.BookSearchResult
import com.quare.bibleplanner.core.model.book.BookId

/*
 * Why: a misspelled book name used to find nothing; when no name contains the query, the closest name's books are
 * returned instead, tolerating a letter swapped, missing, extra or that sounds alike.
 */
fun interface SearchBooks {
    operator fun invoke(
        query: String,
        bookNames: Map<BookId, String>,
    ): BookSearchResult
}
