package com.quare.bibleplanner.bridge

import com.quare.bibleplanner.feature.subscriptiondetails.presentation.model.FailedPaymentUiModel
import com.quare.bibleplanner.feature.subscriptiondetails.presentation.model.ProPerk
import com.quare.bibleplanner.feature.subscriptiondetails.presentation.model.SubscriptionDetailsUiState

internal fun SubscriptionDetailsUiState.toJs(): JsSubscriptionDetailsState = when (this) {
    SubscriptionDetailsUiState.Loading -> createEmptyJsState(
        status = "loading",
        perks = emptyList(),
        failedPayment = null,
    )

    is SubscriptionDetailsUiState.Free -> createEmptyJsState(
        status = "free",
        perks = perks,
        failedPayment = failedPayment,
    )

    is SubscriptionDetailsUiState.Loaded -> JsSubscriptionDetailsState(
        status = "loaded",
        planType = planType.name.lowercase(),
        purchaseDate = purchaseDate?.toString(),
        expirationDate = expirationDate?.toString(),
        isEndless = isEndless,
        willRenew = willRenew,
        store = store?.name?.lowercase(),
        management = management.name.lowercase(),
        hasManagePage = hasManagePage,
        switchTargetPlan = planSwitch?.targetPlan?.name?.lowercase(),
        switchPriceText = planSwitch?.targetPriceText,
        switchSavingsPercent = planSwitch?.savingsPercent,
        switchTiming = planSwitch?.timing?.name?.lowercase(),
        pendingTargetPlan = pendingChange?.targetPlan?.name?.lowercase(),
        pendingEffectiveDate = pendingChange?.effectiveDate?.toString(),
        failedPayment = failedPayment?.toJs(),
        isOffline = isOffline,
        isBusy = isBusy,
        dialog = dialog?.name?.lowercase(),
        perks = perks.toJs(),
    )
}

private fun List<ProPerk>.toJs(): Array<String> = map { perk -> perk.name.lowercase() }.toTypedArray()

private fun FailedPaymentUiModel.toJs(): JsFailedPayment = JsFailedPayment(
    proEndDate = proEndDate?.toString(),
    hasPaymentPage = hasPaymentPage,
)

private fun createEmptyJsState(
    status: String,
    perks: List<ProPerk>,
    failedPayment: FailedPaymentUiModel?,
): JsSubscriptionDetailsState = JsSubscriptionDetailsState(
    status = status,
    planType = null,
    purchaseDate = null,
    expirationDate = null,
    isEndless = false,
    willRenew = false,
    store = null,
    management = null,
    hasManagePage = false,
    switchTargetPlan = null,
    switchPriceText = null,
    switchSavingsPercent = null,
    switchTiming = null,
    pendingTargetPlan = null,
    pendingEffectiveDate = null,
    failedPayment = failedPayment?.toJs(),
    isOffline = false,
    isBusy = false,
    dialog = null,
    perks = perks.toJs(),
)
