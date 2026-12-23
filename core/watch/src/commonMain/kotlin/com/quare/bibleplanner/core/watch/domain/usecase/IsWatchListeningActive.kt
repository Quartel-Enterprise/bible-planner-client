package com.quare.bibleplanner.core.watch.domain.usecase

import com.quare.bibleplanner.core.model.book.ChapterLocationModel
import com.quare.bibleplanner.core.model.plan.PlanDayLocationModel

// Why: with no chapter it asks about the day's whole reading.
fun interface IsWatchListeningActive {
    operator fun invoke(
        day: PlanDayLocationModel,
        chapter: ChapterLocationModel?,
    ): Boolean
}
