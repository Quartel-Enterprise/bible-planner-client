package com.quare.bibleplanner.core.provider.billing.domain.model

/*
 * Why: the App Store moves a plan of the same level to another duration only at the renewal, and tells the app nothing
 * until then, so the change the subscriber made is kept here to show it as scheduled. The renewal it waits for is
 * an instant (epoch milliseconds), the same one the subscription reports, whatever time zone the device is in.
 */
data class PendingPlanChange(
    val targetPlan: ProPlanType,
    val fromProductIdentifier: String,
    val effectiveTimestamp: Long,
)
