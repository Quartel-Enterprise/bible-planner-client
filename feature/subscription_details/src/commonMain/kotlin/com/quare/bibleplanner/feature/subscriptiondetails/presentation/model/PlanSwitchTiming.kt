package com.quare.bibleplanner.feature.subscriptiondetails.presentation.model

enum class PlanSwitchTiming {
    // Why: Google Play moves to the annual plan at once, charges its full price today and adds the unused monthly days.
    CHARGED_TODAY_DAYS_ADDED,

    // Why: the App Store moves to the annual plan (a level above) at once, charges it today and refunds the rest.
    CHARGED_TODAY_REST_REFUNDED,

    // Why: moving to the monthly plan charges nothing today; the store bills it from the current renewal date.
    AT_NEXT_RENEWAL,

    // Why: the website's customer portal makes the change, in a new tab.
    IN_PORTAL,
}
