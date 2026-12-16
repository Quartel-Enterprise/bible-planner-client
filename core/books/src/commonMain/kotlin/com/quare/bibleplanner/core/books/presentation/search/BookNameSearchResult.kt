package com.quare.bibleplanner.core.books.presentation.search

import com.quare.bibleplanner.core.books.domain.model.BookSearchCorrection
import com.quare.bibleplanner.core.model.book.BookId

/*
 * Why: correction is null while a tapped suggestion is pinned, since the person already chose the name. pinnedName is
 * that suggestion's name and searchedText the query as the search compared it, so a highlight marks what matched.
 */
data class BookNameSearchResult(
    val bookIds: Set<BookId>,
    val correction: BookSearchCorrection?,
    val pinnedName: String?,
    val searchedText: String,
)
