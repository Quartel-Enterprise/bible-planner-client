package com.quare.bibleplanner.windows.bridge.screen.subscription

import com.quare.bibleplanner.feature.subscriptiondetails.presentation.model.PlanSwitchUiModel
import com.quare.bibleplanner.feature.subscriptiondetails.presentation.model.SubscriptionDetailsUiAction
import com.quare.bibleplanner.feature.subscriptiondetails.presentation.model.SubscriptionDetailsUiEvent
import com.quare.bibleplanner.feature.subscriptiondetails.presentation.model.SubscriptionDetailsUiState
import com.quare.bibleplanner.windows.bridge.screen.help.LinkAction

internal class SubscriptionMapper {
    fun mapState(state: SubscriptionDetailsUiState): SubscriptionState = when (state) {
        SubscriptionDetailsUiState.Loading -> SubscriptionState(
            content = SubscriptionContent.Loading,
            loaded = null,
            perks = emptyList(),
        )

        is SubscriptionDetailsUiState.Free -> SubscriptionState(
            content = SubscriptionContent.Free,
            loaded = null,
            perks = state.perks,
        )

        is SubscriptionDetailsUiState.Loaded -> SubscriptionState(
            content = SubscriptionContent.Loaded,
            loaded = mapLoaded(state),
            perks = state.perks,
        )
    }

    /*
     * Why: the app closes a question as it is answered. Offline the ViewModel takes no answer and keeps it open, so
     * asking again would change nothing on screen: it is dismissed instead.
     */
    fun mapEvent(
        event: SubscriptionEvent,
        state: SubscriptionDetailsUiState,
    ): SubscriptionDetailsUiEvent = if (event.isConfirmation && state.isOffline) {
        SubscriptionDetailsUiEvent.OnDialogDismiss
    } else {
        mapEvent(event)
    }

    private val SubscriptionEvent.isConfirmation: Boolean
        get() = this == SubscriptionEvent.ConfirmSwitch || this == SubscriptionEvent.ConfirmCancel

    private val SubscriptionDetailsUiState.isOffline: Boolean
        get() = (this as? SubscriptionDetailsUiState.Loaded)?.isOffline == true

    private fun mapEvent(event: SubscriptionEvent): SubscriptionDetailsUiEvent = when (event) {
        SubscriptionEvent.Manage -> SubscriptionDetailsUiEvent.OnManageSubscriptionClick
        SubscriptionEvent.SwitchPlan -> SubscriptionDetailsUiEvent.OnSwitchPlanClick
        SubscriptionEvent.ConfirmSwitch -> SubscriptionDetailsUiEvent.OnConfirmPlanSwitch
        SubscriptionEvent.CancelSubscription -> SubscriptionDetailsUiEvent.OnCancelSubscriptionClick
        SubscriptionEvent.ConfirmCancel -> SubscriptionDetailsUiEvent.OnConfirmCancel
        SubscriptionEvent.KeepPro -> SubscriptionDetailsUiEvent.OnKeepProClick
        SubscriptionEvent.DismissDialog -> SubscriptionDetailsUiEvent.OnDialogDismiss
        SubscriptionEvent.SeePro -> SubscriptionDetailsUiEvent.OnSeeProClick
        SubscriptionEvent.Back -> SubscriptionDetailsUiEvent.Dismiss
    }

    // Why: null for what only a store's app does: Apple's subscriptions, and a plan changed without a page.
    fun mapActionOrNull(action: SubscriptionDetailsUiAction): LinkAction? = when (action) {
        is SubscriptionDetailsUiAction.OpenLink -> LinkAction.OpenLink(action.url)

        SubscriptionDetailsUiAction.OpenAppleSubscriptions,
        is SubscriptionDetailsUiAction.ShowPlanChangeMessage,
        -> null
    }

    private fun mapLoaded(state: SubscriptionDetailsUiState.Loaded): LoadedSubscriptionState = LoadedSubscriptionState(
        plan = state.planType,
        purchaseDate = state.purchaseDate?.date,
        expirationDate = state.expirationDate?.date,
        isEndless = state.isEndless,
        willRenew = state.willRenew,
        store = state.store,
        management = state.management,
        hasManagePage = state.hasManagePage,
        planSwitch = state.planSwitch?.let(::mapSwitch),
        isOffline = state.isOffline,
        dialog = state.dialog,
    )

    private fun mapSwitch(planSwitch: PlanSwitchUiModel): PlanSwitchState = PlanSwitchState(
        target = planSwitch.targetPlan,
        price = planSwitch.targetPriceText,
        savingsPercent = planSwitch.savingsPercent,
    )
}
