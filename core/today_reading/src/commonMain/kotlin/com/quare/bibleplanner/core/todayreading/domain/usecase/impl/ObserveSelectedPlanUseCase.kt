package com.quare.bibleplanner.core.todayreading.domain.usecase.impl

import com.quare.bibleplanner.core.date.GetToday
import com.quare.bibleplanner.core.plan.domain.repository.PlanRepository
import com.quare.bibleplanner.core.plan.domain.usecase.GetPlansByWeekUseCase
import com.quare.bibleplanner.core.plan.domain.usecase.ResolvePlanStatus
import com.quare.bibleplanner.core.todayreading.domain.model.SelectedPlanModel
import com.quare.bibleplanner.core.todayreading.domain.usecase.ObserveSelectedPlan
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map

class ObserveSelectedPlanUseCase(
    private val planRepository: PlanRepository,
    private val getPlansByWeek: GetPlansByWeekUseCase,
    private val resolvePlanStatus: ResolvePlanStatus,
    private val getToday: GetToday,
) : ObserveSelectedPlan {
    @OptIn(ExperimentalCoroutinesApi::class)
    override fun invoke(): Flow<SelectedPlanModel> = planRepository
        .getSelectedReadingPlanFlow()
        .distinctUntilChanged()
        .flatMapLatest { readingPlanType ->
            getPlansByWeek(readingPlanType).map { weeks ->
                SelectedPlanModel(
                    readingPlanType = readingPlanType,
                    weeks = weeks,
                    status = resolvePlanStatus(
                        weeks = weeks,
                        today = getToday(),
                    ),
                )
            }
        }
}
