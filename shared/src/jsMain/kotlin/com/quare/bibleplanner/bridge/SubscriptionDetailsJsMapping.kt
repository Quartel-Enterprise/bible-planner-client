package com.quare.bibleplanner.bridge

import com.quare.bibleplanner.feature.subscriptiondetails.presentation.model.SubscriptionDetailsUiState

internal fun SubscriptionDetailsUiState.toJs(): JsSubscriptionDetailsState = when (this) {
    SubscriptionDetailsUiState.Loading -> createEmptyJsState(status = "loading")

    SubscriptionDetailsUiState.Free -> createEmptyJsState(status = "free")

    is SubscriptionDetailsUiState.Loaded -> JsSubscriptionDetailsState(
        status = "loaded",
        planType = planType.name.lowercase(),
        purchaseDate = purchaseDate?.toString(),
        expirationDate = expirationDate?.toString(),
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
        isOffline = isOffline,
        isBusy = isBusy,
        dialog = dialog?.name?.lowercase(),
    )
}

private fun createEmptyJsState(status: String): JsSubscriptionDetailsState = JsSubscriptionDetailsState(
    status = status,
    planType = null,
    purchaseDate = null,
    expirationDate = null,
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
    isOffline = false,
    isBusy = false,
    dialog = null,
)
