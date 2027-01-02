package com.quare.bibleplanner.core.plan.domain.usecase

import com.quare.bibleplanner.core.date.GetToday
import com.quare.bibleplanner.core.plan.domain.repository.PlanRepository
import kotlinx.coroutines.flow.first

// Why: only the selected plan is considered, matching the streak the plan screen shows.
class GetReadingStreakUseCase(
    private val getPlansByWeekUseCase: GetPlansByWeekUseCase,
    private val planRepository: PlanRepository,
    private val resolvePlanStatus: ResolvePlanStatus,
    private val getToday: GetToday,
) : GetReadingStreak {
    override suspend fun invoke(): Int {
        val readingPlanType = planRepository.getSelectedReadingPlanFlow().first()
        return resolvePlanStatus(
            weeks = getPlansByWeekUseCase(readingPlanType).first(),
            today = getToday(),
        ).shownStreakDays
    }
}
