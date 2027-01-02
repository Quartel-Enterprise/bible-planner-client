package com.quare.bibleplanner.windows.bridge.screen.completion

import com.quare.bibleplanner.core.model.plan.DayTimingState
import kotlinx.datetime.LocalDate
import kotlinx.serialization.Serializable

/*
 * Why: study is null while what its button offers loads, which the rest doesn't wait for, and reminderOffer when there is
 * nothing to offer.
 */
@Serializable
internal data class CompletedDayState(
    val timing: DayTimingState,
    val plannedReadDate: LocalDate?,
    val reading: String,
    val chapterCount: Int,
    val study: CompletedStudyState?,
    val reminderOffer: ReminderOfferState?,
)
