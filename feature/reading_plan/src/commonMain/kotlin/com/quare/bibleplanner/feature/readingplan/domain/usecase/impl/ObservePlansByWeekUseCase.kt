package com.quare.bibleplanner.feature.readingplan.domain.usecase.impl

import com.quare.bibleplanner.core.model.plan.PlanDayLocationModel
import com.quare.bibleplanner.core.model.plan.PlansModel
import com.quare.bibleplanner.core.model.plan.ReadingPlanType
import com.quare.bibleplanner.core.model.plan.WeekPlanModel
import com.quare.bibleplanner.core.plan.domain.repository.DayRepository
import com.quare.bibleplanner.core.plan.domain.usecase.GetPlansByWeekUseCase
import com.quare.bibleplanner.feature.readingplan.domain.usecase.ObservePlansByWeek
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

// Why: the stored dates are merged here, not in GetPlansByWeekUseCase, as only the plan screen needs them.
internal class ObservePlansByWeekUseCase(
    private val getPlansByWeek: GetPlansByWeekUseCase,
    private val dayRepository: DayRepository,
) : ObservePlansByWeek {
    override fun invoke(): Flow<PlansModel> = combine(
        getPlansByWeek(),
        dayRepository.getReadTimestampsFlow(),
    ) { plans, readTimestamps ->
        PlansModel(
            chronologicalOrder = plans.chronologicalOrder.withStoredReadTimestamps(
                readingPlanType = ReadingPlanType.CHRONOLOGICAL,
                readTimestamps = readTimestamps,
            ),
            booksOrder = plans.booksOrder.withStoredReadTimestamps(
                readingPlanType = ReadingPlanType.BOOKS,
                readTimestamps = readTimestamps,
            ),
        )
    }

    private fun List<WeekPlanModel>.withStoredReadTimestamps(
        readingPlanType: ReadingPlanType,
        readTimestamps: Map<PlanDayLocationModel, Long>,
    ): List<WeekPlanModel> = map { week ->
        week.copy(
            days = week.days.map { day ->
                val storedTimestamp = readTimestamps[
                    PlanDayLocationModel(
                        weekNumber = week.number,
                        dayNumber = day.number,
                        readingPlanType = readingPlanType,
                    ),
                ]
                // Why: unmarking a chapter elsewhere leaves the date of its day stored.
                if (day.isRead && storedTimestamp != null) day.copy(readTimestamp = storedTimestamp) else day
            },
        )
    }
}
