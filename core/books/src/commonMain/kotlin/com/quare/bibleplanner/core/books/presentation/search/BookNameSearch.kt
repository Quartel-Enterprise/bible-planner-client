package com.quare.bibleplanner.core.books.presentation.search

import com.quare.bibleplanner.core.books.domain.usecase.SearchBooks
import com.quare.bibleplanner.core.model.book.BookId

/*
 * Why: the name search the Books and Episodes tabs share: a typo still finds its closest book, and a tapped suggestion
 * ("Jó") shows that book, not every name containing "jo", until the search text changes again. It holds the pinned
 * suggestion, so each ViewModel gets its own.
 */
class BookNameSearch(
    private val searchBooks: SearchBooks,
) {
    private var pinnedSuggestionId: BookId? = null

    fun pin(bookId: BookId) {
        pinnedSuggestionId = bookId
    }

    fun unpin() {
        pinnedSuggestionId = null
    }

    fun search(
        query: String,
        bookNames: Map<BookId, String>,
    ): BookNameSearchResult {
        val result = searchBooks(
            query = query,
            bookNames = bookNames,
        )
        val pinnedName = pinnedSuggestionId?.let(bookNames::get)?.takeIf { name -> name == query }
        if (pinnedName == null) {
            return BookNameSearchResult(
                bookIds = result.bookIds.toSet(),
                correction = result.correction,
                pinnedName = null,
                searchedText = result.searchedText,
            )
        }
        return BookNameSearchResult(
            bookIds = bookNames.filterValues { name -> name == pinnedName || name.endsWith(" $pinnedName") }.keys,
            correction = null,
            pinnedName = pinnedName,
            searchedText = result.searchedText,
        )
    }
}
