package com.quare.bibleplanner.core.provider.billing.domain.model

enum class PlanChangeOutcome {
    // Why: the store moved the subscription to the new plan at once (Google Play, or an App Store upgrade).
    APPLIED,

    // Why: the store keeps the current plan until the renewal, when the new one starts.
    SCHEDULED,
}
