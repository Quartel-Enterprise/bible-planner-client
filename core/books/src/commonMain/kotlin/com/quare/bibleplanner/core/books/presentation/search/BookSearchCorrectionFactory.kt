package com.quare.bibleplanner.core.books.presentation.search

import com.quare.bibleplanner.core.books.domain.model.BookSearchCorrection
import com.quare.bibleplanner.core.books.presentation.model.BookSearchCorrectionModel
import com.quare.bibleplanner.core.books.presentation.model.BookSearchSuggestionModel
import com.quare.bibleplanner.core.model.book.BookId

private const val MAX_SEARCH_SUGGESTIONS = 3

/*
 * Why: when the filters leave none of the corrected books, the screen says nothing was found instead. shownBookIds are
 * the books the list shows, in its order; isAllowed tells whether a book would pass the screen's own filters.
 */
fun createSearchCorrection(
    correction: BookSearchCorrection?,
    typedQuery: String,
    bookNames: Map<BookId, String>,
    shownBookIds: List<BookId>,
    isAllowed: (BookId) -> Boolean,
): BookSearchCorrectionModel? = correction?.takeIf { shownBookIds.isNotEmpty() }?.let { safeCorrection ->
    fun nameOf(bookId: BookId): String = bookNames[bookId] ?: bookId.name
    // Why: when the filters hide the closest book, the card names the one the list does show.
    val shownBookId = shownBookIds.find { bookId -> bookId == safeCorrection.bookId } ?: shownBookIds.first()
    BookSearchCorrectionModel(
        shownName = nameOf(shownBookId),
        typedQuery = typedQuery.trim(),
        // Why: a suggestion the filters would hide would lead straight to "No books found".
        suggestions = safeCorrection.alternatives
            .filter { bookId -> bookId in bookNames && isAllowed(bookId) }
            .take(MAX_SEARCH_SUGGESTIONS)
            .map { bookId ->
                BookSearchSuggestionModel(
                    id = bookId,
                    name = nameOf(bookId),
                )
            },
    )
}
