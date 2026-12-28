package com.quare.bibleplanner.core.watch.domain.usecase

import com.quare.bibleplanner.core.plan.domain.repository.PlanRepository
import com.quare.bibleplanner.core.plan.domain.usecase.GetPlansByWeekUseCase
import com.quare.bibleplanner.core.plan.domain.usecase.ResolvePlanStatus
import com.quare.bibleplanner.core.watch.domain.model.WatchPlanModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map

internal class ObserveWatchPlanUseCase(
    private val planRepository: PlanRepository,
    private val getPlansByWeek: GetPlansByWeekUseCase,
    private val resolvePlanStatus: ResolvePlanStatus,
) : ObserveWatchPlan {
    @OptIn(ExperimentalCoroutinesApi::class)
    override fun invoke(): Flow<WatchPlanModel> = planRepository
        .getSelectedReadingPlanFlow()
        .distinctUntilChanged()
        .flatMapLatest { readingPlanType ->
            getPlansByWeek(readingPlanType).map { weeks ->
                WatchPlanModel(
                    readingPlanType = readingPlanType,
                    weeks = weeks,
                    status = resolvePlanStatus(weeks),
                )
            }
        }
}
