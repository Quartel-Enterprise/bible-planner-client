package com.quare.bibleplanner.feature.read.presentation.daycompletion

import com.quare.bibleplanner.core.covers.domain.finale.BookFinales
import com.quare.bibleplanner.core.loginnudge.domain.usecase.RequestLoginNudgeIfNeeded
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.model.book.ChapterLocationModel
import com.quare.bibleplanner.core.model.navigation.AppBackStack
import com.quare.bibleplanner.core.model.plan.PlanDayLocationModel

internal class ReadMarkFollowUps(
    private val bookFinales: BookFinales,
    private val requestLoginNudgeIfNeeded: RequestLoginNudgeIfNeeded,
    private val appBackStack: AppBackStack,
) {
    suspend fun prepare(bookId: BookId) {
        bookFinales.prepare(bookId)
    }

    fun start(
        chapter: ChapterLocationModel,
        completedDay: PlanDayLocationModel?,
        dayCompletion: ReadDayCompletion,
    ): ReadMarkFollowUp = ReadMarkFollowUp(
        bookFinales = bookFinales,
        requestLoginNudgeIfNeeded = requestLoginNudgeIfNeeded,
        appBackStack = appBackStack,
        chapter = chapter,
        completedDay = completedDay,
        dayCompletion = dayCompletion,
    )
}
