package com.quare.bibleplanner.feature.paywall.presentation.model

sealed interface PaywallUiState {
    data class Success(
        val subscriptionPlans: List<SubscriptionPlanPresentationModel>,
        val billingOperation: PaywallBillingOperation?,
        val storeName: String,
        val premiumFeatures: List<PremiumFeature>,
    ) : PaywallUiState {
        // Why: the screens lock their buttons while either operation runs, whichever it is.
        val isPurchasing: Boolean
            get() = billingOperation != null
    }

    data object Error : PaywallUiState

    data object Loading : PaywallUiState
}
