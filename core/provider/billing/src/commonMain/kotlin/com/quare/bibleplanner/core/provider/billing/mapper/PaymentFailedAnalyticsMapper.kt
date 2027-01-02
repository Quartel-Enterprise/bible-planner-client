package com.quare.bibleplanner.core.provider.billing.mapper

import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsParams
import com.quare.bibleplanner.core.provider.billing.domain.model.PaymentFailedSource
import com.quare.bibleplanner.core.provider.billing.domain.model.PurchasedSubscription
import com.quare.bibleplanner.core.provider.billing.domain.model.SubscriptionStatus

private const val UNKNOWN_STORE = "none"

// Why: the warning's events are sent from three screens, and have to carry the same parameters.
fun SubscriptionStatus.toPaymentFailedParams(source: PaymentFailedSource): Map<String, Any> = mapOf(
    AnalyticsParams.SOURCE to source.name.lowercase(),
    AnalyticsParams.STORE to ((this as? PurchasedSubscription)?.store?.name?.lowercase() ?: UNKNOWN_STORE),
    AnalyticsParams.IS_PRO to (this is SubscriptionStatus.Pro),
)
