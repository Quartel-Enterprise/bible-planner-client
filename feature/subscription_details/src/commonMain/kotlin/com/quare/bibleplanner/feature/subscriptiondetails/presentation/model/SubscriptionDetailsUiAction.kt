package com.quare.bibleplanner.feature.subscriptiondetails.presentation.model

import com.quare.bibleplanner.core.provider.billing.domain.model.ProPlanType
import kotlinx.datetime.LocalDateTime

sealed interface SubscriptionDetailsUiAction {
    data class OpenLink(
        val url: String,
    ) : SubscriptionDetailsUiAction

    // Why: Apple's subscriptions sheet, which Swift presents in the app (and macOS 27.3 on), opening the App Store before.
    data object OpenAppleSubscriptions : SubscriptionDetailsUiAction

    data class ShowPlanChangeMessage(
        val message: PlanChangeMessage,
        val plan: ProPlanType,
        // Why: the renewal the monthly plan is billed or starts from; null for the other messages.
        val date: LocalDateTime?,
    ) : SubscriptionDetailsUiAction
}
