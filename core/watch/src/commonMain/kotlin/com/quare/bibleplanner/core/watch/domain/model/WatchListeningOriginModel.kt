package com.quare.bibleplanner.core.watch.domain.model

import com.quare.bibleplanner.core.chapterlistening.domain.model.ListeningSegmentModel
import com.quare.bibleplanner.core.model.plan.PlanDayLocationModel

data class WatchListeningOriginModel(
    val day: PlanDayLocationModel,
    val rowIndex: Int,
    val segment: ListeningSegmentModel,
)
