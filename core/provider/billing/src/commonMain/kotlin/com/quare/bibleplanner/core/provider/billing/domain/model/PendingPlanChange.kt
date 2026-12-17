package com.quare.bibleplanner.core.provider.billing.domain.model

import kotlinx.datetime.LocalDateTime

/*
 * Why: the App Store moves a plan of the same level to another duration only at the renewal, and tells the app nothing
 * until then, so the change the subscriber made is kept here to show it as scheduled.
 */
data class PendingPlanChange(
    val targetPlan: ProPlanType,
    val fromProductIdentifier: String,
    val effectiveDate: LocalDateTime,
)
