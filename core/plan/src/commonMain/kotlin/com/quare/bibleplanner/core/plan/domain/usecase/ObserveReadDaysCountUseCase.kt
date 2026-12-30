package com.quare.bibleplanner.core.plan.domain.usecase

import com.quare.bibleplanner.core.plan.domain.repository.PlanRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map

class ObserveReadDaysCountUseCase(
    private val getPlansByWeekUseCase: GetPlansByWeekUseCase,
    private val planRepository: PlanRepository,
) : ObserveReadDaysCount {
    @OptIn(ExperimentalCoroutinesApi::class)
    override fun invoke(): Flow<Int> = planRepository
        .getSelectedReadingPlanFlow()
        .distinctUntilChanged()
        .flatMapLatest { readingPlanType -> getPlansByWeekUseCase(readingPlanType) }
        .map { weeks -> weeks.sumOf { week -> week.days.count { day -> day.isRead } } }
        .distinctUntilChanged()
}
