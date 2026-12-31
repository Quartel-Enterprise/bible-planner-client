package com.quare.bibleplanner.feature.read.presentation.daycompletion

import com.quare.bibleplanner.core.covers.domain.finale.BookFinales
import com.quare.bibleplanner.core.loginnudge.domain.usecase.RequestLoginNudgeIfNeeded
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.model.book.ChapterLocationModel
import com.quare.bibleplanner.core.model.navigation.AppBackStack
import com.quare.bibleplanner.core.model.plan.PlanDayLocationModel
import com.quare.bibleplanner.core.review.domain.isReaderOnTop

/*
 * Why: one chapter can end a book and a day at once, and each has something to show. They come one after the other: the
 * book's finale, the day's sheet or banner, then the login nudge.
 */
internal class ReadMarkFollowUp(
    private val bookFinales: BookFinales,
    private val requestLoginNudgeIfNeeded: RequestLoginNudgeIfNeeded,
    private val appBackStack: AppBackStack,
    private val chapter: ChapterLocationModel,
    private val completedDay: PlanDayLocationModel?,
    private val dayCompletion: ReadDayCompletion,
) {
    /*
     * Why: that the book ended is only known once the chapter is saved, so the day waits for it. Where no finale shows,
     * the day is celebrated on the tap.
     */
    private val isDayPresentedOnTap = completedDay != null && !bookFinales.areShown.value
    var isRead = false
        private set
    private var finishedBooks: List<BookId> = emptyList()

    init {
        if (isDayPresentedOnTap) completedDay?.let(dayCompletion::present)
    }

    suspend fun mark(toggle: suspend () -> Boolean) {
        finishedBooks = bookFinales.findFinishedBy { isRead = toggle() }
    }

    suspend fun present() {
        bookFinales.presentLastOf(
            finishedBooks = finishedBooks,
            onOver = ::presentDayAndNudge,
        )
    }

    private suspend fun presentDayAndNudge() {
        if (isRead && !isDayPresentedOnTap) presentDay()
        // Why: an earlier mark already waits for the day to close, and asks for the nudge once for both.
        if (dayCompletion.isCloseAwaited) return
        val hasCelebratedDay = dayCompletion.awaitClosed()
        // Why: the day's sheet leads to its study, and the nudge doesn't follow the person there.
        if (!hasCelebratedDay || appBackStack.entries.value.isReaderOnTop) requestLoginNudgeIfNeeded()
    }

    private suspend fun presentDay() {
        if (completedDay != null) {
            dayCompletion.present(completedDay)
        } else {
            dayCompletion.checkChapter(
                bookId = chapter.bookId,
                chapterNumber = chapter.chapterNumber,
            )
        }
    }
}
