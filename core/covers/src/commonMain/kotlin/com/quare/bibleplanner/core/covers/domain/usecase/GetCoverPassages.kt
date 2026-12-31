package com.quare.bibleplanner.core.covers.domain.usecase

import com.quare.bibleplanner.core.books.domain.model.reference.ScripturePassage
import com.quare.bibleplanner.core.covers.domain.model.BookCoverVerses
import com.quare.bibleplanner.core.model.book.BookDataModel

/*
 * Why: ObserveCoverPassages for a screen that already observes the book: it reads the book once more, and its answer may
 * come after the screen's own. verses are the book's in CoverRepository.observeVerses, and seenCompletedAt its moment in
 * BookFinaleRepository.observeSeenCompletions: the finale is judged from the book itself, so the two never disagree.
 */
fun interface GetCoverPassages {
    operator fun invoke(
        book: BookDataModel,
        verses: BookCoverVerses,
        seenCompletedAt: Long?,
    ): List<ScripturePassage>
}
