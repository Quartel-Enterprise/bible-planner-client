package com.quare.bibleplanner.windows.bridge.screen.reminder

import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.serialization.Serializable

/*
 * Why: the notifications Windows has to have planned, in place of any other. Of the ones already shown only those of
 * unreadDates stay; null leaves them all, since with the reminder off nobody follows what was read.
 */
@Serializable
internal data class RemindersState(
    val time: LocalTime,
    val planned: List<PlannedReminderState>,
    val snoozed: SnoozedReminderState?,
    val unreadDates: List<LocalDate>?,
)
