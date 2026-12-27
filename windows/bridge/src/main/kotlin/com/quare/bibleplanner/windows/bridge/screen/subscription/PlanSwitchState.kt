package com.quare.bibleplanner.windows.bridge.screen.subscription

import com.quare.bibleplanner.core.provider.billing.domain.model.ProPlanType
import kotlinx.serialization.Serializable

// Why: price is null when the prices couldn't be read, and savingsPercent for a plan that saves nothing.
@Serializable
internal data class PlanSwitchState(
    val target: ProPlanType,
    val price: String?,
    val savingsPercent: Int?,
)
