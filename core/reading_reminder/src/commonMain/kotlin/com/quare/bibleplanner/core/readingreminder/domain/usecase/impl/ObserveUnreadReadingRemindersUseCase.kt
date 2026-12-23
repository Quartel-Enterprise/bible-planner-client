package com.quare.bibleplanner.core.readingreminder.domain.usecase.impl

import com.quare.bibleplanner.core.model.plan.ReadingPlanType
import com.quare.bibleplanner.core.model.plan.WeekPlanModel
import com.quare.bibleplanner.core.plan.domain.repository.PlanRepository
import com.quare.bibleplanner.core.plan.domain.usecase.GetPlansByWeekUseCase
import com.quare.bibleplanner.core.readingreminder.domain.mapper.toReadingReminder
import com.quare.bibleplanner.core.readingreminder.domain.model.PlannedReadingReminderModel
import com.quare.bibleplanner.core.readingreminder.domain.usecase.ObserveUnreadReadingReminders
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map

// Why: by the date each day is planned for, and not by which one is today, which changes while this is followed.
internal class ObserveUnreadReadingRemindersUseCase(
    private val planRepository: PlanRepository,
    private val getPlansByWeek: GetPlansByWeekUseCase,
) : ObserveUnreadReadingReminders {
    @OptIn(ExperimentalCoroutinesApi::class)
    override fun invoke(): Flow<List<PlannedReadingReminderModel>> = planRepository
        .getSelectedReadingPlanFlow()
        .flatMapLatest { readingPlanType ->
            getPlansByWeek(readingPlanType).map { weeks -> weeks.toUnreadReminders(readingPlanType) }
        }

    private fun List<WeekPlanModel>.toUnreadReminders(
        readingPlanType: ReadingPlanType,
    ): List<PlannedReadingReminderModel> {
        val totalDays = sumOf { week -> week.days.size }
        return flatMap { week ->
            week.days.filterNot { day -> day.isRead }.mapNotNull { day ->
                day.plannedReadDate?.let { date ->
                    PlannedReadingReminderModel(
                        date = date,
                        reminder = day.toReadingReminder(
                            weekNumber = week.number,
                            readingPlanType = readingPlanType,
                            totalDays = totalDays,
                        ),
                    )
                }
            }
        }
    }
}
