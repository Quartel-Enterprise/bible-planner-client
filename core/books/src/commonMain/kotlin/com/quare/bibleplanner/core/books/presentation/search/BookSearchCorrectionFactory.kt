package com.quare.bibleplanner.core.books.presentation.search

import com.quare.bibleplanner.core.books.presentation.model.BookSearchCorrectionModel
import com.quare.bibleplanner.core.books.presentation.model.BookSearchSuggestionModel
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.search.domain.model.NameMatchCorrection
import com.quare.bibleplanner.core.search.presentation.buildSearchCorrection

// Why: the shared correction card, with the book models every native UI draws it from.
fun createSearchCorrection(
    correction: NameMatchCorrection<BookId>?,
    typedQuery: String,
    bookNames: Map<BookId, String>,
    shownBookIds: List<BookId>,
    isAllowed: (BookId) -> Boolean,
): BookSearchCorrectionModel? = buildSearchCorrection(
    correction = correction,
    typedQuery = typedQuery,
    names = bookNames,
    shownIds = shownBookIds,
    isAllowed = isAllowed,
)?.let { model ->
    BookSearchCorrectionModel(
        shownName = model.shownName,
        typedQuery = model.typedQuery,
        suggestions = model.suggestions.map { suggestion ->
            BookSearchSuggestionModel(
                id = suggestion.id,
                name = suggestion.name,
            )
        },
    )
}
