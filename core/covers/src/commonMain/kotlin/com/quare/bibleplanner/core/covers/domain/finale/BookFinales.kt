package com.quare.bibleplanner.core.covers.domain.finale

import com.quare.bibleplanner.core.covers.domain.model.BookFinaleStep
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.model.route.BookDetailsNavRoute
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow

/*
 * Why: chooses the moment of a book's finale, one for the whole app. Whoever marks chapters calls findFinishedBy around
 * the mark and then presentLastOf, whose onOver runs once the finale is over, so what else the reading brings up (the
 * day's sheet, the login nudge) comes after it. That a book is finished and its finale unseen is in BookCoverState, not here:
 * a finale that finds no moment waits on the book's page.
 */
interface BookFinales {
    // Why: false until the flag answers, while the covers are off and in an app that doesn't draw the finale yet.
    val areShown: StateFlow<Boolean>

    // Why: a finale about to show, or showing, right after a reading: nothing may be asked over it.
    val isPresenting: Boolean

    // Why: a book just finished here whose finale is over, or had no moment: the time to ask for a review.
    val settledBooks: SharedFlow<BookId>

    suspend fun findFinishedBy(mark: suspend () -> Unit): List<BookId>

    /*
     * Why: with two books finished at once only the last one opens a sheet, and the others wait on their pages. onOver
     * runs at once with no finale to show, and never when the person opened another screen meanwhile: what comes after a
     * reading isn't for there.
     */
    suspend fun presentLastOf(
        finishedBooks: List<BookId>,
        onOver: suspend () -> Unit,
    )

    // Why: on the book's own page its finale plays in place, with no sheet to wait for.
    suspend fun awaitOnPage(
        finishedBooks: List<BookId>,
        step: StateFlow<BookFinaleStep>,
        onOver: suspend () -> Unit,
    )

    /*
     * Why: brings the wide cover ahead of the last chapter, so the sheet doesn't wait for a download. It waits for the
     * book to be near its end, or every book opened would download one.
     */
    suspend fun prepare(bookId: BookId)

    // Why: a page under another screen, or without its cover yet, keeps the finale for when it can be seen.
    fun observeCanPlayOn(page: BookDetailsNavRoute): Flow<Boolean>
}
