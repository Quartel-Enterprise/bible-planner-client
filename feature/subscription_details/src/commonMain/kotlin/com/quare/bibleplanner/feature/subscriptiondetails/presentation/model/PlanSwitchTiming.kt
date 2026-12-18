package com.quare.bibleplanner.feature.subscriptiondetails.presentation.model

enum class PlanSwitchTiming {
    // Why: Google Play moves to the annual plan at once, charges its full price today and adds the unused monthly days.
    CHARGED_TODAY_DAYS_ADDED,

    // Why: the App Store moves to the annual plan (a level above) at once, charges it today and refunds the rest.
    CHARGED_TODAY_REST_REFUNDED,

    // Why: Google Play moves to the monthly plan at once and first charges it on the current renewal date.
    SWITCHED_NOW_BILLED_AT_RENEWAL,

    // Why: the App Store moves to the monthly plan (a level below) only at the renewal, charging nothing before.
    AT_NEXT_RENEWAL,

    // Why: the website's customer portal makes the change, in a new tab.
    IN_PORTAL,
}
