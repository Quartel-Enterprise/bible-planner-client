package com.quare.bibleplanner.core.provider.billing.domain.usecase

import com.quare.bibleplanner.core.provider.billing.domain.model.SubscriptionStatus

// Why: null when there is no page to change the payment in, as for a website subscription with no portal to hand out.
fun interface GetPaymentPageUrl {
    operator fun invoke(status: SubscriptionStatus): String?
}
