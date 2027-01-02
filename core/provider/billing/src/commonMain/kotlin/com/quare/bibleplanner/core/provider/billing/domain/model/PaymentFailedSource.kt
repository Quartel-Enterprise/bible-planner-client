package com.quare.bibleplanner.core.provider.billing.domain.model

// Why: where the person sees that the payment failed, as the analytics events tell it.
enum class PaymentFailedSource {
    STARTUP,
    PROFILE,
    SUBSCRIPTION_DETAILS,
}
