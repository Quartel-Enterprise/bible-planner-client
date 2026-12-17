package com.quare.bibleplanner.feature.subscriptiondetails.presentation.model

enum class PlanSwitchTiming {
    // Why: Google Play moves to the new plan at once and first charges it on the current renewal date.
    AT_ONCE_CHARGED_AT_RENEWAL,

    // Why: the App Store decides, by the plans' levels, whether it moves now or at the renewal, and shows it first.
    DECIDED_BY_APP_STORE,

    // Why: the website's customer portal makes the change, in a new tab.
    IN_PORTAL,
}
