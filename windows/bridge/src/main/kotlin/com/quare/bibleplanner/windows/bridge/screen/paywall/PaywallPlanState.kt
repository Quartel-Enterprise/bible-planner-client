package com.quare.bibleplanner.windows.bridge.screen.paywall

import com.quare.bibleplanner.feature.paywall.domain.model.SubscriptionPlanType
import kotlinx.serialization.Serializable

// Why: savePercentage is null for a plan that saves nothing.
@Serializable
internal data class PaywallPlanState(
    val type: SubscriptionPlanType,
    val price: String,
    val savePercentage: Int?,
    val isSelected: Boolean,
)
