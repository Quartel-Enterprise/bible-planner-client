package com.quare.bibleplanner.feature.subscriptiondetails.presentation.model

enum class PlanChangeMessage {
    // Why: the annual plan started now and was charged today.
    CHARGED_TODAY,

    // Why: Google Play moved to the monthly plan now; it is first charged on the date.
    BILLED_FROM_RENEWAL,

    // Why: the App Store keeps the annual plan until the date, when the monthly one starts.
    STARTS_AT_RENEWAL,

    // Why: the monthly plan applies, with no renewal date to name.
    SWITCHED_TO_MONTHLY,
    UNDONE,
    FAILED,
}
