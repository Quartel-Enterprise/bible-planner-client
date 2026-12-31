package com.quare.bibleplanner.core.covers.domain.usecase.impl

import com.quare.bibleplanner.core.books.domain.model.reference.ScripturePassage
import com.quare.bibleplanner.core.books.domain.repository.BooksRepository
import com.quare.bibleplanner.core.covers.domain.model.BookFinaleState
import com.quare.bibleplanner.core.covers.domain.model.CoverVerses
import com.quare.bibleplanner.core.covers.domain.repository.BookFinaleRepository
import com.quare.bibleplanner.core.covers.domain.repository.CoverRepository
import com.quare.bibleplanner.core.covers.domain.usecase.ObserveCoverPassages
import com.quare.bibleplanner.core.covers.domain.usecase.ObserveCoversEnabled
import com.quare.bibleplanner.core.model.book.BookDataModel
import com.quare.bibleplanner.core.model.book.BookId
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf

internal class ObserveCoverPassagesUseCase(
    private val observeCoversEnabled: ObserveCoversEnabled,
    private val coverRepository: CoverRepository,
    private val booksRepository: BooksRepository,
    private val finaleRepository: BookFinaleRepository,
    private val stateMapper: BookCoverStateMapper,
    private val versesJoiner: CoverVersesJoiner,
) : ObserveCoverPassages {
    @OptIn(ExperimentalCoroutinesApi::class)
    override fun invoke(bookId: BookId): Flow<List<ScripturePassage>> = observeCoversEnabled()
        .flatMapLatest { isEnabled -> if (isEnabled) observePassages(bookId) else flowOf(emptyList()) }
        .distinctUntilChanged()

    private fun observePassages(bookId: BookId): Flow<List<ScripturePassage>> = combine(
        coverRepository.observeVerses(bookId),
        booksRepository.getBookByIdFlow(bookId),
        finaleRepository.observeSeenCompletions(),
    ) { verses, book, seenCompletions ->
        val state = book?.let {
            stateMapper.map(
                book = it,
                seenCompletedAt = seenCompletions[bookId],
            )
        }
        val finaleVerses = if (state?.finale == BookFinaleState.SEEN) verses?.finale.orEmpty() else emptyList()
        versesJoiner.join(verses?.scene.orEmpty() + finaleVerses).map { passage ->
            passage.toScripturePassage(
                bookId = bookId,
                book = book,
            )
        }
    }

    private fun CoverVerses.toScripturePassage(
        bookId: BookId,
        book: BookDataModel?,
    ): ScripturePassage = ScripturePassage(
        bookId = bookId,
        chapterNumber = chapterNumber,
        startVerse = startVerse,
        // Why: a single verse has no end, or its title would read "2:10-10".
        endVerse = endVerse.takeIf { it > startVerse },
        isChapterRead = book?.chapters?.find { it.number == chapterNumber }?.isRead == true,
    )
}
