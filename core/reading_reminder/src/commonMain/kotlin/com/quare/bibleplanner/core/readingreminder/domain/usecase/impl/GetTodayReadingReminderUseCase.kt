package com.quare.bibleplanner.core.readingreminder.domain.usecase.impl

import com.quare.bibleplanner.core.books.domain.repository.BooksRepository
import com.quare.bibleplanner.core.plan.domain.repository.PlanRepository
import com.quare.bibleplanner.core.plan.domain.usecase.GetPlansByWeekUseCase
import com.quare.bibleplanner.core.readingreminder.domain.mapper.UnreadReadingRemindersMapper
import com.quare.bibleplanner.core.readingreminder.domain.model.ReadingReminderModel
import com.quare.bibleplanner.core.readingreminder.domain.usecase.GetTodayReadingReminder
import kotlinx.coroutines.flow.first

/*
 * Why: today is the plan's own today, the day the plan screen highlights, also when the person is behind or ahead:
 * the reminder is about the day's reading, not about catching up.
 */
internal class GetTodayReadingReminderUseCase(
    private val planRepository: PlanRepository,
    private val booksRepository: BooksRepository,
    private val getPlansByWeek: GetPlansByWeekUseCase,
    private val unreadReadingRemindersMapper: UnreadReadingRemindersMapper,
) : GetTodayReadingReminder {
    override suspend fun invoke(): ReadingReminderModel? {
        val readingPlanType = planRepository.getSelectedReadingPlanFlow().first()
        val weeks = getPlansByWeek(readingPlanType).first()
        val today = weeks.firstNotNullOfOrNull { week -> week.days.find { day -> day.isToday } } ?: return null
        return unreadReadingRemindersMapper
            .map(
                weeks = weeks,
                lastReadDate = unreadReadingRemindersMapper.getLastReadDate(booksRepository.getBooks()),
                readingPlanType = readingPlanType,
            ).find { planned -> planned.date == today.plannedReadDate }
            ?.reminder
    }
}
