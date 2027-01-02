package com.quare.bibleplanner.core.todayreading.domain.model

import com.quare.bibleplanner.core.model.plan.PassageModel
import com.quare.bibleplanner.core.model.plan.PlanDayLocationModel
import com.quare.bibleplanner.core.model.plan.PlanMode

sealed interface TodayReadingModel {
    // Why: what a widget marks and opens, the same on every platform. Null when today has nothing left to read.
    val dayToRead: PlanDayLocationModel?
        get() = (this as? Due)?.day

    // Why: the first day still unread, which may be an earlier one than the day planned for today.
    data class Due(
        val mode: PlanMode,
        val day: PlanDayLocationModel,
        val dayIndex: Int,
        val totalDays: Int,
        val passages: List<PassageModel>,
        val streakDays: Int,
    ) : TodayReadingModel

    data class UpToDate(
        val mode: PlanMode,
        val nextDay: PlanDayLocationModel,
        val nextDayIndex: Int,
        val totalDays: Int,
        val nextPassages: List<PassageModel>,
        val streakDays: Int,
    ) : TodayReadingModel

    data class PlanDone(
        val totalDays: Int,
    ) : TodayReadingModel
}
