package com.quare.bibleplanner.core.readingreminder.domain.mapper

import com.quare.bibleplanner.core.date.LocalDateTimeProvider
import com.quare.bibleplanner.core.model.book.BookDataModel
import com.quare.bibleplanner.core.model.plan.PlanDayLocationModel
import com.quare.bibleplanner.core.model.plan.ReadingPlanType
import com.quare.bibleplanner.core.model.plan.WeekPlanModel
import com.quare.bibleplanner.core.plan.domain.getGlobalDayIndex
import com.quare.bibleplanner.core.plan.domain.readingStreak
import com.quare.bibleplanner.core.readingreminder.domain.model.PlannedReadingReminderModel
import com.quare.bibleplanner.core.readingreminder.domain.model.ReadingReminderMessage
import com.quare.bibleplanner.core.readingreminder.domain.model.ReadingReminderModel
import kotlinx.datetime.LocalDate
import kotlinx.datetime.daysUntil

/*
 * Why: some platforms plan the reminder many days ahead, so what each day says is worked out for its own date as if
 * nothing else were read until then: a day after the next one to read already finds that one behind.
 */
internal class UnreadReadingRemindersMapper(
    private val localDateTimeProvider: LocalDateTimeProvider,
) {
    fun map(
        weeks: List<WeekPlanModel>,
        books: List<BookDataModel>,
        readingPlanType: ReadingPlanType,
    ): List<PlannedReadingReminderModel> {
        val days = weeks.flatMap { week -> week.days }
        val streakDays = days.readingStreak
        val lastReadDate = books.getLastReadDate()
        return weeks
            .flatMap { week -> week.days.map { day -> week.number to day } }
            .mapIndexedNotNull { index, (weekNumber, day) ->
                day.plannedReadDate?.takeUnless { day.isRead }?.let { date ->
                    PlannedReadingReminderModel(
                        date = date,
                        reminder = ReadingReminderModel(
                            location = PlanDayLocationModel(
                                weekNumber = weekNumber,
                                dayNumber = day.number,
                                readingPlanType = readingPlanType,
                            ),
                            passages = day.passages,
                            dayIndex = getGlobalDayIndex(
                                weekNumber = weekNumber,
                                dayNumber = day.number,
                            ),
                            totalDays = days.size,
                            message = getMessage(
                                date = date,
                                readDaysBefore = streakDays.takeIf { it == index },
                                lastReadDate = lastReadDate,
                            ),
                        ),
                    )
                }
            }
    }

    // Why: readDaysBefore is null when some day before this one is still unread.
    private fun getMessage(
        date: LocalDate,
        readDaysBefore: Int?,
        lastReadDate: LocalDate?,
    ): ReadingReminderMessage = when {
        readDaysBefore != null && readDaysBefore >= MIN_STREAK_DAYS -> ReadingReminderMessage.KeepStreak(readDaysBefore)
        readDaysBefore != null -> ReadingReminderMessage.Today
        lastReadDate != null && lastReadDate.daysUntil(date) >= MIN_DAYS_AWAY -> ReadingReminderMessage.ComeBack
        else -> ReadingReminderMessage.CatchUp
    }

    // Why: by chapter, since whoever reads every day without finishing a day of the plan isn't away.
    private fun List<BookDataModel>.getLastReadDate(): LocalDate? = flatMap { book -> book.chapters }
        .filter { chapter -> chapter.isRead || chapter.verses.any { verse -> verse.isRead } }
        .mapNotNull { chapter -> chapter.readUpdatedAt }
        .maxOrNull()
        ?.let { timestamp -> localDateTimeProvider.getLocalDateTime(timestamp).date }

    private companion object {
        // Why: one day read is no streak to keep yet.
        const val MIN_STREAK_DAYS = 2

        // Why: two whole days with no reading; a single one missed is not being away.
        const val MIN_DAYS_AWAY = 3
    }
}
