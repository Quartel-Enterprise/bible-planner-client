package com.quare.bibleplanner.windows.bridge.screen.paywall

import com.quare.bibleplanner.feature.paywall.presentation.model.PaywallBillingOperation
import kotlinx.serialization.Serializable

/*
 * Why: maxFreeNotes is what the free plan stops at, which the unlimited notes say. operation is null while nothing is
 * being bought or restored.
 */
@Serializable
internal data class PaywallState(
    val content: PaywallContent,
    val plans: List<PaywallPlanState>,
    val features: List<PaywallFeatureKind>,
    val maxFreeNotes: Int?,
    val operation: PaywallBillingOperation?,
    val storeName: String,
)
