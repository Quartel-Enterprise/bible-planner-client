package com.quare.bibleplanner.core.covers.domain.usecase.impl

import com.quare.bibleplanner.core.books.domain.model.reference.ScripturePassage
import com.quare.bibleplanner.core.books.domain.repository.BooksRepository
import com.quare.bibleplanner.core.covers.domain.repository.BookFinaleRepository
import com.quare.bibleplanner.core.covers.domain.repository.CoverRepository
import com.quare.bibleplanner.core.covers.domain.usecase.GetCoverPassages
import com.quare.bibleplanner.core.covers.domain.usecase.ObserveCoverPassages
import com.quare.bibleplanner.core.model.book.BookId
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged

internal class ObserveCoverPassagesUseCase(
    private val coverRepository: CoverRepository,
    private val booksRepository: BooksRepository,
    private val finaleRepository: BookFinaleRepository,
    private val getCoverPassages: GetCoverPassages,
) : ObserveCoverPassages {
    override fun invoke(bookId: BookId): Flow<List<ScripturePassage>> = combine(
        coverRepository.observeVerses(bookId),
        booksRepository.getBookByIdFlow(bookId),
        finaleRepository.observeSeenCompletions(),
    ) { verses, book, seenCompletions ->
        if (verses == null || book == null) return@combine emptyList()
        getCoverPassages(
            book = book,
            verses = verses,
            seenCompletedAt = seenCompletions[bookId],
        )
    }.distinctUntilChanged()
}
