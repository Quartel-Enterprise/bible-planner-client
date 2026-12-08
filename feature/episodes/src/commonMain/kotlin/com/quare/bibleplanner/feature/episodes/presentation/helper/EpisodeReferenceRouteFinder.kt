package com.quare.bibleplanner.feature.episodes.presentation.helper

import com.quare.bibleplanner.core.books.domain.model.reference.ScriptureReferenceSearch
import com.quare.bibleplanner.core.books.domain.model.reference.toReadNavRoute
import com.quare.bibleplanner.core.books.domain.repository.BooksRepository
import com.quare.bibleplanner.core.books.domain.usecase.FindScripturePassages
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.model.route.ReadNavRoute
import kotlinx.coroutines.flow.first

/*
 * Why: a reference on the stage ("Gênesis 1:1") opens the reader in the person's own Bible version, so it is read
 * as the books search reads one, and its text may differ from the one quoted in the audio.
 */
internal class EpisodeReferenceRouteFinder(
    private val findScripturePassages: FindScripturePassages,
    private val booksRepository: BooksRepository,
) {
    suspend fun findRouteOrNull(
        reference: String,
        bookNames: Map<BookId, String>,
    ): ReadNavRoute? {
        val result = findScripturePassages(
            query = reference,
            books = booksRepository.getBooksFlow().first(),
            bookNames = bookNames,
        ) as? ScriptureReferenceSearch.Passages ?: return null
        // Why: the search also matches names the reference only starts ("Jó" finds Josué first), so the exact one wins.
        val passage = result.passages.firstOrNull { candidate ->
            bookNames[candidate.bookId]?.let { name -> reference.isOfBook(name) } == true
        } ?: result.passages.firstOrNull() ?: return null
        return passage.toReadNavRoute()
    }

    private fun String.isOfBook(bookName: String): Boolean = trim().lowercase().startsWith(bookName.lowercase() + " ")
}
