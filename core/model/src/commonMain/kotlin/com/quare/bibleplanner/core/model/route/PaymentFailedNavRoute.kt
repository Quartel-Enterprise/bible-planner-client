package com.quare.bibleplanner.core.model.route

import kotlinx.serialization.Serializable

@Serializable
data class PaymentFailedNavRoute(
    // Why: whether the extra days the store gives already ended, and Pro with them.
    val isProEnded: Boolean,
    // Why: the ISO date ("2027-01-15") of the last day of Pro, null when the store didn't say it.
    val proEndDate: String?,
    val hasPaymentPage: Boolean,
) : NavRoute
