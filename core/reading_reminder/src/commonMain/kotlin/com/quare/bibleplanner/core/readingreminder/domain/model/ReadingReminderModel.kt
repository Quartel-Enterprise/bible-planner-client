package com.quare.bibleplanner.core.readingreminder.domain.model

import com.quare.bibleplanner.core.model.plan.PassageModel
import com.quare.bibleplanner.core.model.plan.PlanDayLocationModel

data class ReadingReminderModel(
    val location: PlanDayLocationModel,
    val passages: List<PassageModel>,
    val dayIndex: Int,
    val totalDays: Int,
    val message: ReadingReminderMessage,
)
