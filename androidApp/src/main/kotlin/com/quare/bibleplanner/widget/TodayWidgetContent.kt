package com.quare.bibleplanner.widget

import com.quare.bibleplanner.core.model.plan.PlanDayLocationModel
import com.quare.bibleplanner.core.todayreading.domain.model.TodayReadingState

internal data class TodayWidgetContent(
    val state: TodayReadingState,
    val title: String,
    val headline: String,
    val detail: String,
    val progress: Float,
    val progressText: String,
    val markAsReadText: String,
    val dayToRead: PlanDayLocationModel?,
)
