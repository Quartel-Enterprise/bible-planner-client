package com.quare.bibleplanner.core.provider.billing.domain.usecase

import com.quare.bibleplanner.core.provider.billing.domain.model.PlanChangeOutcome
import com.quare.bibleplanner.core.provider.billing.domain.model.ProPlanType

fun interface ChangeSubscriptionPlan {
    suspend operator fun invoke(targetPlan: ProPlanType): Result<PlanChangeOutcome>
}
