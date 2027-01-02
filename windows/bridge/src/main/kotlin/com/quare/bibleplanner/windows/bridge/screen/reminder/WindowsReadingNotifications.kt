package com.quare.bibleplanner.windows.bridge.screen.reminder

import com.quare.bibleplanner.core.model.plan.PassageModel
import com.quare.bibleplanner.core.readingreminder.domain.model.PlannedReadingReminderModel
import com.quare.bibleplanner.core.readingreminder.domain.model.ReadingReminderMessage
import com.quare.bibleplanner.core.readingreminder.domain.model.ReadingReminderModel
import com.quare.bibleplanner.core.readingreminder.domain.model.SnoozedReadingReminderModel
import com.quare.bibleplanner.core.readingreminder.domain.scheduler.PlannedReadingNotifications
import com.quare.bibleplanner.core.utils.locale.Language
import com.quare.bibleplanner.windows.bridge.screen.readingplan.toState
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.update
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime

/*
 * Why: the app plans them with Windows, which shows them with the app closed. Here is only what they have to be, null
 * until the scheduler says it, so the app never drops the ones there are before. It writes the texts itself, in the
 * language it shows.
 */
internal class WindowsReadingNotifications : PlannedReadingNotifications {
    private val planned = MutableStateFlow<RemindersState?>(null)

    val state: Flow<RemindersState> = planned.filterNotNull()

    override suspend fun replacePlanned(
        reminders: List<PlannedReadingReminderModel>,
        snoozed: SnoozedReadingReminderModel?,
        time: LocalTime,
        language: Language,
    ) {
        planned.value = RemindersState(
            time = time,
            planned = reminders.map { planned ->
                mapReminder(
                    date = planned.date,
                    reminder = planned.reminder,
                )
            },
            snoozed = snoozed?.let { putOff ->
                SnoozedReminderState(
                    until = putOff.until,
                    reminder = mapReminder(
                        date = putOff.until.date,
                        reminder = putOff.reminder,
                    ),
                )
            },
            unreadDates = null,
        )
    }

    override suspend fun dismissShownExcept(dates: Set<LocalDate>) {
        planned.update { state -> state?.copy(unreadDates = dates.sorted()) }
    }

    private fun mapReminder(
        date: LocalDate,
        reminder: ReadingReminderModel,
    ): PlannedReminderState = PlannedReminderState(
        date = date,
        plan = reminder.location.readingPlanType,
        weekNumber = reminder.location.weekNumber,
        dayNumber = reminder.location.dayNumber,
        passages = reminder.passages.map(PassageModel::toState),
        dayIndex = reminder.dayIndex,
        dayCount = reminder.totalDays,
        message = reminder.message.toKind(),
        streakDays = (reminder.message as? ReadingReminderMessage.KeepStreak)?.days,
    )

    private fun ReadingReminderMessage.toKind(): ReminderMessageKind = when (this) {
        ReadingReminderMessage.Today -> ReminderMessageKind.TODAY
        is ReadingReminderMessage.KeepStreak -> ReminderMessageKind.KEEP_STREAK
        ReadingReminderMessage.CatchUp -> ReminderMessageKind.CATCH_UP
        ReadingReminderMessage.ComeBack -> ReminderMessageKind.COME_BACK
    }
}
