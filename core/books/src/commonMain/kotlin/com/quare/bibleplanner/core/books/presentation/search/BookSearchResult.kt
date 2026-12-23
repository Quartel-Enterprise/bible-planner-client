package com.quare.bibleplanner.core.books.presentation.search

import com.quare.bibleplanner.core.books.domain.model.reference.ScriptureReferenceSearch
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.search.domain.model.NameMatchCorrection

/*
 * Why: reference is null when the text names no chapter. names are what a correction calls each book, with the
 * chapter and verses typed when the book has them ("Gênesis 2"), so neither the card nor a suggestion drops them;
 * idsWithPassage are those books.
 */
data class BookSearchResult(
    val ids: Set<BookId>,
    val reference: ScriptureReferenceSearch?,
    val correction: NameMatchCorrection<BookId>?,
    val names: Map<BookId, String>,
    val idsWithPassage: Set<BookId>,
    val pinnedName: String?,
    val searchedText: String,
)
