package com.quare.bibleplanner.core.provider.billing.mapper

import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsParams
import com.quare.bibleplanner.core.provider.billing.domain.model.PaymentFailedSource
import com.quare.bibleplanner.core.provider.billing.domain.model.PurchaseStore
import com.quare.bibleplanner.core.provider.billing.domain.model.SubscriptionStatus

private const val UNKNOWN_STORE = "none"

// Why: the warning's events are sent from three screens, and have to carry the same parameters.
fun SubscriptionStatus.toPaymentFailedParams(source: PaymentFailedSource): Map<String, Any> = mapOf(
    AnalyticsParams.SOURCE to source.name.lowercase(),
    AnalyticsParams.STORE to (storeOrNull?.name?.lowercase() ?: UNKNOWN_STORE),
    AnalyticsParams.IS_PRO to (this is SubscriptionStatus.Pro),
)

private val SubscriptionStatus.storeOrNull: PurchaseStore?
    get() = when (this) {
        SubscriptionStatus.Free -> null
        is SubscriptionStatus.Pro -> store
        is SubscriptionStatus.EndedByFailedPayment -> store
    }
