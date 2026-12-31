package com.quare.bibleplanner.core.covers.domain.usecase.impl

import com.quare.bibleplanner.core.books.domain.model.reference.ScripturePassage
import com.quare.bibleplanner.core.covers.domain.model.BookCoverVerses
import com.quare.bibleplanner.core.covers.domain.model.BookFinaleState
import com.quare.bibleplanner.core.covers.domain.usecase.GetBookCoverState
import com.quare.bibleplanner.core.covers.domain.usecase.GetCoverPassages
import com.quare.bibleplanner.core.model.book.BookDataModel

internal class GetCoverPassagesUseCase(
    private val getBookCoverState: GetBookCoverState,
    private val versesJoiner: CoverVersesJoiner,
) : GetCoverPassages {
    override fun invoke(
        book: BookDataModel,
        verses: BookCoverVerses,
        seenCompletedAt: Long?,
    ): List<ScripturePassage> {
        val finale = getBookCoverState(
            book = book,
            seenCompletedAt = seenCompletedAt,
        ).finale
        val finaleVerses = if (finale == BookFinaleState.SEEN) verses.finale else emptyList()
        return versesJoiner.join(verses.scene + finaleVerses).map { passage ->
            ScripturePassage(
                bookId = book.id,
                chapterNumber = passage.chapterNumber,
                startVerse = passage.startVerse,
                // Why: a single verse has no end, or its title would read "2:10-10".
                endVerse = passage.endVerse.takeIf { it > passage.startVerse },
                isChapterRead = book.chapters.find { it.number == passage.chapterNumber }?.isRead == true,
            )
        }
    }
}
