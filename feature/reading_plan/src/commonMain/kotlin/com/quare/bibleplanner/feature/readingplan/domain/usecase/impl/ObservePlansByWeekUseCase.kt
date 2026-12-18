package com.quare.bibleplanner.feature.readingplan.domain.usecase.impl

import com.quare.bibleplanner.core.model.plan.PlanDayLocationModel
import com.quare.bibleplanner.core.model.plan.PlansModel
import com.quare.bibleplanner.core.model.plan.ReadingPlanType
import com.quare.bibleplanner.core.model.plan.WeekPlanModel
import com.quare.bibleplanner.core.plan.domain.repository.DayRepository
import com.quare.bibleplanner.core.plan.domain.usecase.GetPlansByWeekUseCase
import com.quare.bibleplanner.feature.readingplan.domain.usecase.ObservePlansByWeek
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn

// Why: the stored dates are merged here, not in GetPlansByWeekUseCase, as only the plan screen needs them.
internal class ObservePlansByWeekUseCase(
    private val getPlansByWeek: GetPlansByWeekUseCase,
    private val dayRepository: DayRepository,
    private val mergeDispatcher: CoroutineDispatcher = Dispatchers.Default,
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
    }.flowOn(mergeDispatcher)

    private fun List<WeekPlanModel>.withStoredReadTimestamps(
        readingPlanType: ReadingPlanType,
        readTimestamps: Map<PlanDayLocationModel, Long>,
    ): List<WeekPlanModel> {
        val bulkTimestamps = findBulkTimestamps()
        return map { week ->
            week.copy(
                days = week.days.map { day ->
                    val storedTimestamp = readTimestamps[
                        PlanDayLocationModel(
                            weekNumber = week.number,
                            dayNumber = day.number,
                            readingPlanType = readingPlanType,
                        ),
                    ]
                    day.copy(
                        readTimestamp = when {
                            // Why: unmarking a chapter elsewhere leaves the date of its day stored.
                            !day.isRead -> null

                            storedTimestamp != null -> storedTimestamp

                            else -> day.readTimestamp.takeUnless { it in bulkTimestamps }
                        },
                    )
                },
            )
        }
    }

    /*
     * Why: the first sign-in dates every chapter read before dates were kept with that very moment,
     * here and on the devices that sync it. That many days finished at one instant say nothing about
     * when they were read, so they count as undated.
     */
    private fun List<WeekPlanModel>.findBulkTimestamps(): Set<Long> = flatMap { it.days }
        .mapNotNull { it.readTimestamp }
        .groupingBy { it }
        .eachCount()
        .filterValues { it > MAX_DAYS_FINISHED_AT_ONCE }
        .keys

    private companion object {
        const val MAX_DAYS_FINISHED_AT_ONCE = 7
    }
}
