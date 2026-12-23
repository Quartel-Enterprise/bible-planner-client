package com.quare.bibleplanner.core.watch.domain.usecase

import com.quare.bibleplanner.core.chapterlistening.domain.model.ListeningSegmentModel
import com.quare.bibleplanner.core.model.plan.PlanDayLocationModel

// Why: with no segment it asks about the day's whole reading.
fun interface IsWatchListeningActive {
    operator fun invoke(
        day: PlanDayLocationModel,
        segment: ListeningSegmentModel?,
    ): Boolean
}
