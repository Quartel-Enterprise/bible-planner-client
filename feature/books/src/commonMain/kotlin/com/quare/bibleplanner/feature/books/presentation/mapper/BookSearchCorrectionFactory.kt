package com.quare.bibleplanner.feature.books.presentation.mapper

import com.quare.bibleplanner.core.books.domain.model.BookSearchCorrection
import com.quare.bibleplanner.feature.books.presentation.model.BookPresentationModel
import com.quare.bibleplanner.feature.books.presentation.model.BookSearchCorrectionModel
import com.quare.bibleplanner.feature.books.presentation.model.BookSearchSuggestionModel

private const val MAX_SEARCH_SUGGESTIONS = 3

// Why: when the filters leave none of the corrected books, the screen says nothing was found instead.
internal fun createSearchCorrection(
    correction: BookSearchCorrection?,
    typedQuery: String,
    books: List<BookPresentationModel>,
    filtered: List<BookPresentationModel>,
    isAllowedByFilters: (BookPresentationModel) -> Boolean,
): BookSearchCorrectionModel? = correction?.takeIf { filtered.isNotEmpty() }?.let { safeCorrection ->
    val booksById = books.associateBy { book -> book.id }
    // Why: when the filters hide the closest book, the card names the one the list does show.
    val shownBook = filtered.find { book -> book.id == safeCorrection.bookId } ?: filtered.first()
    BookSearchCorrectionModel(
        shownName = shownBook.name,
        typedQuery = typedQuery.trim(),
        // Why: a suggestion the filters would hide would lead straight to "No books found".
        suggestions = safeCorrection.alternatives
            .mapNotNull(booksById::get)
            .filter(isAllowedByFilters)
            .take(MAX_SEARCH_SUGGESTIONS)
            .map { book ->
                BookSearchSuggestionModel(
                    id = book.id,
                    name = book.name,
                )
            },
    )
}
