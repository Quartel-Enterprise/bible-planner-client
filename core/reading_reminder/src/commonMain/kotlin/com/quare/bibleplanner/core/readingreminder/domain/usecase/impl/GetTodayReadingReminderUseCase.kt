package com.quare.bibleplanner.core.readingreminder.domain.usecase.impl

import com.quare.bibleplanner.core.model.plan.PlanDayLocationModel
import com.quare.bibleplanner.core.plan.domain.getGlobalDayIndex
import com.quare.bibleplanner.core.plan.domain.repository.PlanRepository
import com.quare.bibleplanner.core.plan.domain.usecase.GetPlansByWeekUseCase
import com.quare.bibleplanner.core.readingreminder.domain.model.ReadingReminderModel
import com.quare.bibleplanner.core.readingreminder.domain.usecase.GetTodayReadingReminder
import kotlinx.coroutines.flow.first

/*
 * Why: today is the plan's own today, the day the plan screen highlights, also when the person is behind or ahead:
 * the reminder is about the day's reading, not about catching up.
 */
internal class GetTodayReadingReminderUseCase(
    private val planRepository: PlanRepository,
    private val getPlansByWeek: GetPlansByWeekUseCase,
) : GetTodayReadingReminder {
    override suspend fun invoke(): ReadingReminderModel? {
        val readingPlanType = planRepository.getSelectedReadingPlanFlow().first()
        val weeks = getPlansByWeek(readingPlanType).first()
        return weeks.firstNotNullOfOrNull { week ->
            week.days
                .find { day -> day.isToday && !day.isRead }
                ?.let { day ->
                    ReadingReminderModel(
                        location = PlanDayLocationModel(
                            weekNumber = week.number,
                            dayNumber = day.number,
                            readingPlanType = readingPlanType,
                        ),
                        passages = day.passages,
                        dayIndex = getGlobalDayIndex(
                            weekNumber = week.number,
                            dayNumber = day.number,
                        ),
                        totalDays = weeks.sumOf { planWeek -> planWeek.days.size },
                    )
                }
        }
    }
}
