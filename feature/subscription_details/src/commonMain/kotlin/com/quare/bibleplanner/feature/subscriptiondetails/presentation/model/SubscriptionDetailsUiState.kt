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
        // Why: an access granted for life ends centuries from now, a date that means nothing to who reads it.
        val isEndless: Boolean,
        val willRenew: Boolean,
        val store: PurchaseStore?,
        val management: SubscriptionManagement,
        // Why: whether the store or portal managing it has a page to open from here.
        val hasManagePage: Boolean,
        val planSwitch: PlanSwitchUiModel?,
        val pendingChange: PendingPlanChangeUiModel?,
        // Why: null while the renewals are paid.
        val failedPayment: FailedPaymentUiModel?,
        val isOffline: Boolean,
        // Why: a plan change waits on the store's sheet; the buttons stay off until it answers.
        val isBusy: Boolean,
        val dialog: SubscriptionDetailsDialog?,
        // Why: what canceling loses.
        val perks: List<ProPerk>,
    ) : SubscriptionDetailsUiState

    // Why: no Pro subscription (it ended while the screen was open), so the screen invites to the Pro.
    data class Free(
        val perks: List<ProPerk>,
        // Why: set when Pro ended because the renewal was never paid.
        val failedPayment: FailedPaymentUiModel?,
    ) : SubscriptionDetailsUiState
}
