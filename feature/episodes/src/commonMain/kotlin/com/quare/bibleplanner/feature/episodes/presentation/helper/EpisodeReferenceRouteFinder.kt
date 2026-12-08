package com.quare.bibleplanner.feature.episodes.presentation.helper

import com.quare.bibleplanner.core.books.domain.model.reference.ScriptureReferenceSearch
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
        val passage = result.passages.firstOrNull() ?: return null
        val start = passage.startVerse
        return ReadNavRoute(
            bookId = passage.bookId.name,
            chapterNumber = passage.chapterNumber,
            isChapterRead = passage.isChapterRead,
            isFromBookDetails = false,
            targetVerseNumbers = if (start == null) emptyList() else (start..(passage.endVerse ?: start)).toList(),
        )
    }
}
