package com.quare.bibleplanner.core.model.route

import com.quare.bibleplanner.core.model.navigation.OneShotRoute
import kotlinx.serialization.Serializable

// Why: one shot, so the browser's forward button can't bring back a notice already answered or fixed.
@Serializable
data class PaymentFailedNavRoute(
    // Why: whether the extra days the store gives already ended, and Pro with them.
    val isProEnded: Boolean,
    // Why: the ISO date ("2027-01-15") of the last day of Pro, null when the store didn't say it.
    val proEndDate: String?,
    val hasPaymentPage: Boolean,
) : NavRoute,
    OneShotRoute
