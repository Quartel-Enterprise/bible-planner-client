@file:JsExport

package com.quare.bibleplanner.bridge

import com.quare.bibleplanner.core.presentation.bridge.ViewModelHolder
import com.quare.bibleplanner.feature.subscriptiondetails.presentation.model.SubscriptionDetailsUiAction
import com.quare.bibleplanner.feature.subscriptiondetails.presentation.model.SubscriptionDetailsUiEvent
import com.quare.bibleplanner.feature.subscriptiondetails.presentation.viewmodel.SubscriptionDetailsViewModel
import org.koin.mp.KoinPlatform

/*
 * Why: TypeScript can't use the sealed SubscriptionDetailsUiState, so it crosses as plain values: status is "loading",
 * "loaded" or "free" (no Pro subscription), the enums cross as their lowercase keys (planType "monthly", "annual",
 * "unknown"; store "app_store", "play_store", "web"; management "in_app", "portal", "website", "google_play",
 * "app_store_other_app", "app_store_elsewhere", "granted"; switchTiming "charged_today_days_added",
 * "charged_today_rest_refunded", "switched_now_billed_at_renewal", "at_next_renewal", "in_portal"; dialog
 * "confirm_plan_switch", "confirm_cancel") and the dates as local ISO date-times ("2026-01-31T07:05"), each null when
 * unknown or while it isn't "loaded"; isEndless is true for an access granted for life, which has no expirationDate.
 * The switch* values are null when there is no plan to switch to, and pending*
 * when no change waits for the renewal. failedPayment is set while a renewal couldn't be charged, and with "free" when
 * that ended Pro. perks has the ProPerk keys ("day_study", "chat", "listening", "ad_free") of
 * what the Pro gives in this app, empty while "loading".
 */
class JsSubscriptionDetailsState internal constructor(
    val status: String,
    val planType: String?,
    val purchaseDate: String?,
    val expirationDate: String?,
    val isEndless: Boolean,
    val willRenew: Boolean,
    val store: String?,
    val management: String?,
    val hasManagePage: Boolean,
    val switchTargetPlan: String?,
    val switchPriceText: String?,
    val switchSavingsPercent: Int?,
    val switchTiming: String?,
    val pendingTargetPlan: String?,
    val pendingEffectiveDate: String?,
    val failedPayment: JsFailedPayment?,
    val isOffline: Boolean,
    val isBusy: Boolean,
    val dialog: String?,
    val perks: Array<String>,
)

// Why: proEndDate is the last day of Pro, null when the store didn't say it.
class JsFailedPayment internal constructor(
    val proEndDate: String?,
    val hasPaymentPage: Boolean,
)

/*
 * Why: message is the PlanChangeMessage key ("charged_today", "billed_from_renewal", "starts_at_renewal",
 * "switched_to_monthly", "undone", "failed"), plan the plan's key.
 */
class JsPlanChangeMessage internal constructor(
    val message: String,
    val plan: String,
    val date: String?,
)

/*
 * Why: the Pro subscription's page, a dialog route on the web. Every action goes through its ViewModel, which tracks it:
 * the website's own subscription changes and cancels in RevenueCat's customer portal, whose page it hands back for
 * React to open, and one bought in an app says where it can be managed.
 */
class SubscriptionDetailsPresenter {
    private val koin = KoinPlatform.getKoin()
    private val holder = ViewModelHolder(SubscriptionDetailsViewModel::class) { koin.get() }

    fun observeState(onChange: (JsSubscriptionDetailsState) -> Unit): JsWatch {
        val watch = holder.viewModel.stateWatcher.observe { state -> onChange(state.toJs()) }
        return JsWatch(watch::cancel)
    }

    fun observeOpenLink(onOpenLink: (String) -> Unit): JsWatch {
        val watch = holder.viewModel.actionWatcher.observe { action ->
            when (action) {
                is SubscriptionDetailsUiAction.OpenLink -> onOpenLink(action.url)

                // Why: Apple's sheet never reaches the web, and messages have their own watch.
                SubscriptionDetailsUiAction.OpenAppleSubscriptions,
                is SubscriptionDetailsUiAction.ShowPlanChangeMessage,
                -> Unit
            }
        }
        return JsWatch(watch::cancel)
    }

    fun observeMessage(onMessage: (JsPlanChangeMessage) -> Unit): JsWatch {
        val watch = holder.viewModel.actionWatcher.observe { action ->
            if (action is SubscriptionDetailsUiAction.ShowPlanChangeMessage) {
                onMessage(
                    JsPlanChangeMessage(
                        message = action.message.name.lowercase(),
                        plan = action.plan.name.lowercase(),
                        date = action.date?.toString(),
                    ),
                )
            }
        }
        return JsWatch(watch::cancel)
    }

    fun handleManageSubscription() {
        send(SubscriptionDetailsUiEvent.OnManageSubscriptionClick)
    }

    fun handleUpdatePayment() {
        send(SubscriptionDetailsUiEvent.OnUpdatePaymentClick)
    }

    fun handleSwitchPlan() {
        send(SubscriptionDetailsUiEvent.OnSwitchPlanClick)
    }

    fun handleConfirmPlanSwitch() {
        send(SubscriptionDetailsUiEvent.OnConfirmPlanSwitch)
    }

    fun handleUndoPlanChange() {
        send(SubscriptionDetailsUiEvent.OnUndoPlanChangeClick)
    }

    fun handleCancelSubscription() {
        send(SubscriptionDetailsUiEvent.OnCancelSubscriptionClick)
    }

    fun handleConfirmCancel() {
        send(SubscriptionDetailsUiEvent.OnConfirmCancel)
    }

    fun handleKeepPro() {
        send(SubscriptionDetailsUiEvent.OnKeepProClick)
    }

    fun handleDialogDismiss() {
        send(SubscriptionDetailsUiEvent.OnDialogDismiss)
    }

    fun handleSeePro() {
        send(SubscriptionDetailsUiEvent.OnSeeProClick)
    }

    fun handleClose() {
        send(SubscriptionDetailsUiEvent.Dismiss)
    }

    fun dispose() {
        holder.clear()
    }

    private fun send(event: SubscriptionDetailsUiEvent) {
        holder.viewModel.onEvent(event)
    }
}
