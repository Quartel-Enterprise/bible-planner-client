package com.quare.bibleplanner.core.books.presentation.search

import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.search.domain.usecase.MatchNames
import com.quare.bibleplanner.core.search.presentation.NameSearch
import com.quare.bibleplanner.core.search.presentation.NameSearchResult

// Why: the name search the Books and Episodes tabs share, where a tie between names goes to the earlier book.
class BookNameSearch(
    matchNames: MatchNames,
) : NameSearch<BookId>(matchNames) {
    override fun search(
        query: String,
        names: Map<BookId, String>,
    ): NameSearchResult<BookId> = super.search(
        query = query,
        names = names.entries
            .sortedBy { (bookId, _) -> bookId.ordinal }
            .associate { (bookId, name) -> bookId to name },
    )
}
