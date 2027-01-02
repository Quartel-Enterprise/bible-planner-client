package com.quare.bibleplanner.core.readingreminder.domain.scheduler

import com.quare.bibleplanner.core.readingreminder.domain.model.PlannedReadingReminderModel
import com.quare.bibleplanner.core.readingreminder.domain.model.SnoozedReadingReminderModel
import com.quare.bibleplanner.core.utils.locale.Language
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime

// Why: the reminders handed to the system ahead of time, one for each date.
interface PlannedReadingNotifications {
    // Why: what was planned before and isn't in the list, nor is the one put off, goes away.
    suspend fun replacePlanned(
        reminders: List<PlannedReadingReminderModel>,
        snoozed: SnoozedReadingReminderModel?,
        time: LocalTime,
        language: Language,
    )

    // Why: of the ones already shown, only those of the dates given stay.
    suspend fun dismissShownExcept(dates: Set<LocalDate>)
}
