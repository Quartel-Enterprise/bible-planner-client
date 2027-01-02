package com.quare.bibleplanner.core.provider.billing.mapper

import com.quare.bibleplanner.core.provider.billing.domain.model.FailedPayment
import com.quare.bibleplanner.core.provider.billing.domain.model.PurchaseStore
import com.quare.bibleplanner.core.provider.billing.domain.model.SubscriptionStatus
import kotlin.time.Duration
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.milliseconds

// Why: every source of the subscription (the stores' SDKs and RevenueCat's REST API) reads a failed payment the same way.
internal class FailedPaymentMapper {
    /*
     * Why: RevenueCat keeps the failure of a subscription that was never paid again for good. Google Play and the App
     * Store give up charging it within 60 days, and after that it is only a subscription that ended.
     */
    private val recoveryWindow: Duration = 60.days

    fun mapOrNull(
        billingIssueTimestamp: Long?,
        expirationTimestamp: Long?,
        gracePeriodEndTimestamp: Long?,
    ): FailedPayment? = billingIssueTimestamp?.let { detectedTimestamp ->
        FailedPayment(
            detectedTimestamp = detectedTimestamp,
            proEndTimestamp = listOfNotNull(expirationTimestamp, gracePeriodEndTimestamp).maxOrNull(),
        )
    }

    // Why: the stores' SDKs report a failed payment as a renewal turned off, which only the subscriber can do.
    fun mapWillRenew(
        willRenew: Boolean,
        billingIssueTimestamp: Long?,
        unsubscribeTimestamp: Long?,
    ): Boolean = willRenew || (billingIssueTimestamp != null && unsubscribeTimestamp == null)

    fun mapEnded(
        failedPayment: FailedPayment?,
        productIdentifier: String,
        store: PurchaseStore?,
        managementUrl: String?,
        nowTimestamp: Long,
    ): SubscriptionStatus {
        val endTimestamp = failedPayment?.run { proEndTimestamp ?: detectedTimestamp } ?: return SubscriptionStatus.Free
        return if ((nowTimestamp - endTimestamp).milliseconds < recoveryWindow) {
            SubscriptionStatus.EndedByFailedPayment(
                productIdentifier = productIdentifier,
                store = store,
                managementUrl = managementUrl,
                failedPayment = failedPayment,
            )
        } else {
            SubscriptionStatus.Free
        }
    }
}
