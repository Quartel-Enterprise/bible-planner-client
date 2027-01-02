package com.quare.bibleplanner.windows.bridge.screen.reminder

import com.quare.bibleplanner.core.model.plan.ReadingPlanType
import com.quare.bibleplanner.windows.bridge.screen.readingplan.PassageState
import kotlinx.datetime.LocalDate
import kotlinx.serialization.Serializable

@Serializable
internal data class PlannedReminderState(
    val date: LocalDate,
    val plan: ReadingPlanType,
    val weekNumber: Int,
    val dayNumber: Int,
    val passages: List<PassageState>,
    val dayIndex: Int,
    val dayCount: Int,
    val message: ReminderMessageKind,
    // Why: null for every message but the streak's.
    val streakDays: Int?,
)
