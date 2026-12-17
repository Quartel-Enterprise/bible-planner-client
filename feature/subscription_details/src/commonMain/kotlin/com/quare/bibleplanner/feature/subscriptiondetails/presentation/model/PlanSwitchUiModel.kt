package com.quare.bibleplanner.feature.subscriptiondetails.presentation.model

import com.quare.bibleplanner.core.provider.billing.domain.model.ProPlanType

data class PlanSwitchUiModel(
    val targetPlan: ProPlanType,
    // Why: the store's own price text, null when its prices couldn't be read.
    val targetPriceText: String?,
    // Why: how much less the annual plan costs than twelve months, only when switching to it saves something.
    val savingsPercent: Int?,
    val timing: PlanSwitchTiming,
)
