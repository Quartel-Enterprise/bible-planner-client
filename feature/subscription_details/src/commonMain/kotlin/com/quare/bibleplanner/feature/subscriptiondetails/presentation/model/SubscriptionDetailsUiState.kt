package com.quare.bibleplanner.feature.subscriptiondetails.presentation.model

import com.quare.bibleplanner.core.provider.billing.domain.model.ProPlanType
import com.quare.bibleplanner.core.provider.billing.domain.model.PurchaseStore
import kotlinx.datetime.LocalDateTime

sealed interface SubscriptionDetailsUiState {
    data object Loading : SubscriptionDetailsUiState

    data class Loaded(
        val planType: ProPlanType,
        val purchaseDate: LocalDateTime?,
        val expirationDate: LocalDateTime?,
        val willRenew: Boolean,
        val store: PurchaseStore?,
        // Why: only a subscription made on the website has a page of its own; the app stores' pages are fixed.
        val webManagementUrl: String?,
    ) : SubscriptionDetailsUiState

    data object Error : SubscriptionDetailsUiState
}
