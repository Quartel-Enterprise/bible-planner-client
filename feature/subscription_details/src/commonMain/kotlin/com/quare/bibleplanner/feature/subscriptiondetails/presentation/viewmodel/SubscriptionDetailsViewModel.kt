package com.quare.bibleplanner.feature.subscriptiondetails.presentation.viewmodel

import androidx.lifecycle.viewModelScope
import com.quare.bibleplanner.core.date.CurrentTimestampProvider
import com.quare.bibleplanner.core.date.LocalDateTimeProvider
import com.quare.bibleplanner.core.date.ObserveSystemTimeZone
import com.quare.bibleplanner.core.model.Navigator
import com.quare.bibleplanner.core.model.route.PaywallEntrySource
import com.quare.bibleplanner.core.model.route.PaywallNavRoute
import com.quare.bibleplanner.core.model.route.SubscriptionDetailsNavRoute
import com.quare.bibleplanner.core.presentation.TrackedViewModel
import com.quare.bibleplanner.core.presentation.bridge.FlowWatcher
import com.quare.bibleplanner.core.provider.ads.domain.service.RewardedAdService
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsEventNames
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsParams
import com.quare.bibleplanner.core.provider.analytics.domain.usecase.TrackEvent
import com.quare.bibleplanner.core.provider.billing.domain.model.AppSubscriptionCatalog
import com.quare.bibleplanner.core.provider.billing.domain.model.BillingException
import com.quare.bibleplanner.core.provider.billing.domain.model.PendingPlanChange
import com.quare.bibleplanner.core.provider.billing.domain.model.PlanChangeOutcome
import com.quare.bibleplanner.core.provider.billing.domain.model.ProPlanType
import com.quare.bibleplanner.core.provider.billing.domain.model.PurchaseStore
import com.quare.bibleplanner.core.provider.billing.domain.model.SubscriptionStatus
import com.quare.bibleplanner.core.provider.billing.domain.model.store.StorePackage
import com.quare.bibleplanner.core.provider.billing.domain.model.store.StorePackageType
import com.quare.bibleplanner.core.provider.billing.domain.usecase.ChangeSubscriptionPlan
import com.quare.bibleplanner.core.provider.billing.domain.usecase.GetOfferingsResultUseCase
import com.quare.bibleplanner.core.provider.billing.domain.usecase.GetSubscriptionStatusFlowUseCase
import com.quare.bibleplanner.core.provider.billing.domain.usecase.ObservePendingPlanChange
import com.quare.bibleplanner.core.provider.billing.domain.usecase.UndoSubscriptionPlanChange
import com.quare.bibleplanner.feature.subscriptiondetails.presentation.model.PendingPlanChangeUiModel
import com.quare.bibleplanner.feature.subscriptiondetails.presentation.model.PlanChangeMessage
import com.quare.bibleplanner.feature.subscriptiondetails.presentation.model.PlanSwitchTiming
import com.quare.bibleplanner.feature.subscriptiondetails.presentation.model.PlanSwitchUiModel
import com.quare.bibleplanner.feature.subscriptiondetails.presentation.model.ProPerk
import com.quare.bibleplanner.feature.subscriptiondetails.presentation.model.SubscriptionDetailsDialog
import com.quare.bibleplanner.feature.subscriptiondetails.presentation.model.SubscriptionDetailsUiAction
import com.quare.bibleplanner.feature.subscriptiondetails.presentation.model.SubscriptionDetailsUiEvent
import com.quare.bibleplanner.feature.subscriptiondetails.presentation.model.SubscriptionDetailsUiState
import com.quare.bibleplanner.feature.subscriptiondetails.presentation.model.SubscriptionManagement
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import software.quare.connectivity.NetworkConnectivityObserver
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

class SubscriptionDetailsViewModel(
    private val navigator: Navigator,
    private val changeSubscriptionPlan: ChangeSubscriptionPlan,
    private val undoSubscriptionPlanChange: UndoSubscriptionPlanChange,
    private val appSubscriptionCatalog: AppSubscriptionCatalog,
    private val localDateTimeProvider: LocalDateTimeProvider,
    private val currentTimestampProvider: CurrentTimestampProvider,
    getSubscriptionStatusFlow: GetSubscriptionStatusFlowUseCase?,
    getOfferings: GetOfferingsResultUseCase,
    observePendingPlanChange: ObservePendingPlanChange,
    observeSystemTimeZone: ObserveSystemTimeZone,
    networkConnectivityObserver: NetworkConnectivityObserver,
    rewardedAdService: RewardedAdService,
    trackEvent: TrackEvent,
) : TrackedViewModel<SubscriptionDetailsUiEvent>(trackEvent) {
    // Why: having no ads is only something to gain, or to lose, where there are ads.
    private val perks: List<ProPerk> = ProPerk.entries.filter { perk ->
        perk != ProPerk.AD_FREE || rewardedAdService.isSupported
    }

    private val interaction = MutableStateFlow(
        SubscriptionDetailsInteraction(
            isBusy = false,
            dialog = null,
        ),
    )

    // Why: the store's prices, read once for the plan the subscriber could switch to; null while unknown or failed.
    private val offerings: Flow<List<StorePackage>?> = flow { emit(getOfferings().getOrNull()) }
        .onStart { emit(null) }

    private var current: CurrentSubscription? = null

    /*
     * Why: the state keeps dates already converted to the device's time zone, and none of its other sources emits
     * when the zone changes, so the status is sent again to have them converted in the new zone.
     */
    private val statusInCurrentTimeZone: Flow<SubscriptionStatus?> = combine(
        getSubscriptionStatusFlow?.invoke() ?: flowOf(SubscriptionStatus.Free),
        observeSystemTimeZone(),
    ) { status, _ -> status }

    val uiState: StateFlow<SubscriptionDetailsUiState> = combine(
        statusInCurrentTimeZone,
        observePendingPlanChange(),
        offerings,
        networkConnectivityObserver.observe().onStart { emit(true) },
        interaction,
    ) { status, pending, packages, isOnline, interaction ->
        toUiState(
            status = status,
            pending = pending,
            packages = packages,
            isOnline = isOnline,
            interaction = interaction,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = SubscriptionDetailsUiState.Loading,
    )

    // Why: SwiftUI can't collect a Flow; it observes the screen through this, built only when it asks for it.
    val stateWatcher: FlowWatcher<SubscriptionDetailsUiState> by lazy { FlowWatcher(uiState, viewModelScope) }

    /*
     * Why: a Compose dialog route can report one close twice (its back and its scrim), so only the first close counts,
     * and a tap that lands while the screen animates out must not open a store over the profile.
     */
    private var hasLeft = false

    val uiAction: SharedFlow<SubscriptionDetailsUiAction>
        field = MutableSharedFlow<SubscriptionDetailsUiAction>()

    // Why: SwiftUI can't collect a Flow; it observes the actions through this, built only when it asks for it.
    val actionWatcher: FlowWatcher<SubscriptionDetailsUiAction> by lazy { FlowWatcher(uiAction, viewModelScope) }

    // Why: a second tap while a store's page opens would open it twice and count the tap twice.
    private var openPageJob: Job? = null
    private val openPageRepeatGuard = 1.seconds

    // Why: fifty years, leap days included; a grant for life is saved as two hundred.
    private val endlessThreshold = (50 * 365.25).days

    override fun handleEvent(event: SubscriptionDetailsUiEvent) {
        if (event == SubscriptionDetailsUiEvent.Dismiss) {
            leave()
            return
        }
        if (hasLeft) return
        when (event) {
            SubscriptionDetailsUiEvent.OnManageSubscriptionClick -> openManagePage()
            SubscriptionDetailsUiEvent.OnSwitchPlanClick -> askToSwitchPlan()
            SubscriptionDetailsUiEvent.OnConfirmPlanSwitch -> switchPlan()
            SubscriptionDetailsUiEvent.OnUndoPlanChangeClick -> undoPlanChange()
            SubscriptionDetailsUiEvent.OnCancelSubscriptionClick -> askToCancel()
            SubscriptionDetailsUiEvent.OnConfirmCancel -> cancel()
            SubscriptionDetailsUiEvent.OnKeepProClick -> keepPro()
            SubscriptionDetailsUiEvent.OnDialogDismiss -> dismissDialog()
            SubscriptionDetailsUiEvent.OnSeeProClick -> seePro()
            SubscriptionDetailsUiEvent.Dismiss -> Unit
        }
    }

    private fun leave() {
        if (hasLeft) return
        hasLeft = true
        trackEvent(
            name = AnalyticsEventNames.SUBSCRIPTION_DETAILS_DISMISSED,
            params = emptyMap(),
        )
        navigator.navigateBackFrom(SubscriptionDetailsNavRoute)
    }

    // Why: the paywall takes the page's place, as from every other sheet that leads to it, so back skips the page.
    private fun seePro() {
        hasLeft = true
        trackEvent(
            name = AnalyticsEventNames.SUBSCRIPTION_DETAILS_SEE_PRO_CLICKED,
            params = emptyMap(),
        )
        navigator.navigateReplacingTop(PaywallNavRoute(PaywallEntrySource.SUBSCRIPTION_DETAILS))
    }

    private fun toUiState(
        status: SubscriptionStatus?,
        pending: PendingPlanChange?,
        packages: List<StorePackage>?,
        isOnline: Boolean,
        interaction: SubscriptionDetailsInteraction,
    ): SubscriptionDetailsUiState {
        if (status == null) return SubscriptionDetailsUiState.Loading
        if (status !is SubscriptionStatus.Pro) {
            current = null
            return SubscriptionDetailsUiState.Free(perks = perks)
        }
        val management = managementOf(status)
        current = CurrentSubscription(
            status = status,
            management = management,
        )
        val webPortalUrl = status.managementUrl.takeIf { status.store == PurchaseStore.WEB }
        val pendingChange = pending?.let { change ->
            PendingPlanChangeUiModel(
                targetPlan = change.targetPlan,
                effectiveDate = localDateTimeProvider.getLocalDateTime(change.effectiveTimestamp),
            )
        }
        val planSwitch = planSwitchOf(
            status = status,
            management = management,
            hasPendingChange = pendingChange != null,
            packages = packages,
        )
        val dialog = interaction.dialog?.takeIf { dialog ->
            when (dialog) {
                SubscriptionDetailsDialog.CONFIRM_PLAN_SWITCH -> planSwitch != null
                SubscriptionDetailsDialog.CONFIRM_CANCEL -> status.willRenew && management.isManagedHere()
            }
        }
        // Why: a confirmation whose subject went away (a cancel from another device) closes, and never comes back.
        if (dialog != interaction.dialog) this.interaction.update { it.copy(dialog = null) }
        val isEndless = management == SubscriptionManagement.GRANTED && isForLife(status)
        return SubscriptionDetailsUiState.Loaded(
            planType = status.planType,
            purchaseDate = status.purchaseTimestamp?.let(localDateTimeProvider::getLocalDateTime),
            expirationDate = status.expirationTimestamp
                ?.takeUnless { isEndless }
                ?.let(localDateTimeProvider::getLocalDateTime),
            isEndless = isEndless,
            willRenew = status.willRenew,
            store = status.store,
            management = management,
            hasManagePage = when (management) {
                SubscriptionManagement.PORTAL, SubscriptionManagement.WEBSITE -> webPortalUrl != null

                SubscriptionManagement.IN_APP,
                SubscriptionManagement.GOOGLE_PLAY,
                SubscriptionManagement.APP_STORE_OTHER_APP,
                -> true

                SubscriptionManagement.APP_STORE_ELSEWHERE, SubscriptionManagement.GRANTED -> false
            },
            planSwitch = planSwitch,
            pendingChange = pendingChange,
            isOffline = !isOnline,
            isBusy = interaction.isBusy,
            dialog = dialog,
            perks = perks,
        )
    }

    // Why: counted from the day it was granted, since the web's clock is the device's, which may be years off.
    private fun isForLife(status: SubscriptionStatus.Pro): Boolean {
        val expirationTimestamp = status.expirationTimestamp ?: return false
        val startTimestamp = status.purchaseTimestamp ?: currentTimestampProvider.getCurrentTimestamp()
        return (expirationTimestamp - startTimestamp).milliseconds > endlessThreshold
    }

    private fun managementOf(status: SubscriptionStatus.Pro): SubscriptionManagement {
        val soldHere = appSubscriptionCatalog.isSold(status.productIdentifier)
        val hasPortal = status.managementUrl != null
        return when {
            status.store == null -> SubscriptionManagement.GRANTED
            soldHere && status.store == PurchaseStore.WEB && hasPortal -> SubscriptionManagement.PORTAL
            soldHere && status.store != PurchaseStore.WEB -> SubscriptionManagement.IN_APP
            status.store == PurchaseStore.WEB -> SubscriptionManagement.WEBSITE
            status.store == PurchaseStore.PLAY_STORE -> SubscriptionManagement.GOOGLE_PLAY
            appSubscriptionCatalog.store == PurchaseStore.APP_STORE -> SubscriptionManagement.APP_STORE_OTHER_APP
            else -> SubscriptionManagement.APP_STORE_ELSEWHERE
        }
    }

    private fun planSwitchOf(
        status: SubscriptionStatus.Pro,
        management: SubscriptionManagement,
        hasPendingChange: Boolean,
        packages: List<StorePackage>?,
    ): PlanSwitchUiModel? {
        val target = status.planType.toOtherPlan() ?: return null
        val isPlay = status.store == PurchaseStore.PLAY_STORE
        val toAnnual = target == ProPlanType.ANNUAL
        val canSwitchHere = management == SubscriptionManagement.IN_APP || management == SubscriptionManagement.PORTAL
        if (!canSwitchHere || !status.willRenew || hasPendingChange) return null
        val monthly = packages?.firstOrNull { it.type == StorePackageType.MONTHLY }
        val annual = packages?.firstOrNull { it.type == StorePackageType.ANNUAL }
        val targetPackage = if (toAnnual) annual else monthly
        return PlanSwitchUiModel(
            targetPlan = target,
            targetPriceText = targetPackage?.priceString,
            savingsPercent = calculateAnnualSavingsPercent(
                monthly = monthly,
                annual = annual,
            ).takeIf { toAnnual },
            timing = when {
                management == SubscriptionManagement.PORTAL -> PlanSwitchTiming.IN_PORTAL
                isPlay && toAnnual -> PlanSwitchTiming.CHARGED_TODAY_DAYS_ADDED
                isPlay -> PlanSwitchTiming.SWITCHED_NOW_BILLED_AT_RENEWAL
                toAnnual -> PlanSwitchTiming.CHARGED_TODAY_REST_REFUNDED
                else -> PlanSwitchTiming.AT_NEXT_RENEWAL
            },
        )
    }

    private fun calculateAnnualSavingsPercent(
        monthly: StorePackage?,
        annual: StorePackage?,
    ): Int? {
        if (monthly == null || annual == null || monthly.priceMicros <= 0) return null
        val twelveMonths = monthly.priceMicros * MONTHS_IN_YEAR
        // Why: rounded down like the paywall's, so both pages promise the same saving for the same prices.
        val percent = ((twelveMonths - annual.priceMicros) * PERCENT / twelveMonths.toDouble()).toInt()
        return percent.takeIf { it > 0 }
    }

    private fun SubscriptionManagement.isManagedHere(): Boolean =
        this == SubscriptionManagement.IN_APP || this == SubscriptionManagement.PORTAL

    private fun ProPlanType.toOtherPlan(): ProPlanType? = when (this) {
        ProPlanType.MONTHLY -> ProPlanType.ANNUAL
        ProPlanType.ANNUAL -> ProPlanType.MONTHLY
        ProPlanType.UNKNOWN -> null
    }

    private fun loadedOrNull(): SubscriptionDetailsUiState.Loaded? = uiState.value as? SubscriptionDetailsUiState.Loaded

    private fun canAct(state: SubscriptionDetailsUiState.Loaded): Boolean = !state.isOffline && !state.isBusy

    private fun askToSwitchPlan() {
        val state = loadedOrNull() ?: return
        val planSwitch = state.planSwitch ?: return
        if (!canAct(state)) return
        trackEvent(
            name = AnalyticsEventNames.SUBSCRIPTION_PLAN_SWITCH_CLICKED,
            params = mapOf(AnalyticsParams.SUBSCRIPTION_PLAN to planSwitch.targetPlan.toAnalyticsKey()),
        )
        interaction.update { it.copy(dialog = SubscriptionDetailsDialog.CONFIRM_PLAN_SWITCH) }
    }

    private fun switchPlan() {
        val state = loadedOrNull() ?: return
        val planSwitch = state.planSwitch ?: return
        val subscription = current ?: return
        if (state.dialog != SubscriptionDetailsDialog.CONFIRM_PLAN_SWITCH || !canAct(state)) return
        val trackConfirmed = {
            trackEvent(
                name = AnalyticsEventNames.SUBSCRIPTION_PLAN_SWITCH_CONFIRMED,
                params = mapOf(
                    AnalyticsParams.SUBSCRIPTION_PLAN to planSwitch.targetPlan.toAnalyticsKey(),
                    AnalyticsParams.STORE to subscription.status.store.toAnalyticsKey(),
                ),
            )
        }
        if (subscription.management == SubscriptionManagement.PORTAL) {
            interaction.update { it.copy(dialog = null) }
            val portal = subscription.status.managementUrl?.let(SubscriptionDetailsUiAction::OpenLink) ?: return
            // Why: counted only when the portal really opens, not when the repeat guard drops it.
            openPage(
                action = portal,
                onOpen = trackConfirmed,
            )
            return
        }
        trackConfirmed()
        interaction.update {
            it.copy(
                isBusy = true,
                dialog = null,
            )
        }
        viewModelScope.launch {
            val result = changeSubscriptionPlan(planSwitch.targetPlan)
            interaction.update { it.copy(isBusy = false) }
            val outcome = result.getOrNull()
            val error = result.exceptionOrNull()
            trackEvent(
                name = AnalyticsEventNames.SUBSCRIPTION_PLAN_SWITCH_COMPLETED,
                params = mapOf(
                    AnalyticsParams.SUBSCRIPTION_PLAN to planSwitch.targetPlan.toAnalyticsKey(),
                    AnalyticsParams.RESULT to toResultKey(
                        outcome = outcome,
                        error = error,
                    ),
                ),
            )
            val renewalDate = subscription.status.expirationTimestamp?.let(localDateTimeProvider::getLocalDateTime)
            val message = when {
                // Why: a sheet the subscriber closed is their answer, not a failure to report.
                outcome == null && error is BillingException.UserCancelled -> return@launch

                outcome == null -> PlanChangeMessage.FAILED

                // Why: both stores move up to the annual plan at once, charged today.
                planSwitch.targetPlan == ProPlanType.ANNUAL -> PlanChangeMessage.CHARGED_TODAY

                renewalDate == null -> PlanChangeMessage.SWITCHED_TO_MONTHLY

                outcome == PlanChangeOutcome.APPLIED -> PlanChangeMessage.BILLED_FROM_RENEWAL

                else -> PlanChangeMessage.STARTS_AT_RENEWAL
            }
            uiAction.emit(
                SubscriptionDetailsUiAction.ShowPlanChangeMessage(
                    message = message,
                    plan = planSwitch.targetPlan,
                    date = renewalDate.takeIf {
                        message == PlanChangeMessage.BILLED_FROM_RENEWAL ||
                            message == PlanChangeMessage.STARTS_AT_RENEWAL
                    },
                ),
            )
        }
    }

    private fun toResultKey(
        outcome: PlanChangeOutcome?,
        error: Throwable?,
    ): String = when {
        outcome != null -> outcome.name.lowercase()
        error is BillingException.UserCancelled -> RESULT_CANCELED
        else -> RESULT_FAILED
    }

    private fun undoPlanChange() {
        val state = loadedOrNull() ?: return
        if (state.pendingChange == null || !canAct(state)) return
        interaction.update { it.copy(isBusy = true) }
        viewModelScope.launch {
            val result = undoSubscriptionPlanChange()
            interaction.update { it.copy(isBusy = false) }
            val error = result.exceptionOrNull()
            if (error is BillingException.UserCancelled) return@launch
            if (result.isSuccess) {
                trackEvent(
                    name = AnalyticsEventNames.SUBSCRIPTION_PLAN_CHANGE_UNDONE,
                    params = mapOf(AnalyticsParams.SUBSCRIPTION_PLAN to state.planType.toAnalyticsKey()),
                )
            }
            uiAction.emit(
                SubscriptionDetailsUiAction.ShowPlanChangeMessage(
                    message = if (result.isSuccess) PlanChangeMessage.UNDONE else PlanChangeMessage.FAILED,
                    plan = state.planType,
                    date = null,
                ),
            )
        }
    }

    private fun askToCancel() {
        val state = loadedOrNull() ?: return
        if (state.management != SubscriptionManagement.IN_APP && state.management != SubscriptionManagement.PORTAL) {
            return
        }
        if (!state.willRenew || !canAct(state)) return
        trackEvent(
            name = AnalyticsEventNames.SUBSCRIPTION_CANCEL_CLICKED,
            params = mapOf(AnalyticsParams.SUBSCRIPTION_PLAN to state.planType.toAnalyticsKey()),
        )
        interaction.update { it.copy(dialog = SubscriptionDetailsDialog.CONFIRM_CANCEL) }
    }

    private fun cancel() {
        val state = loadedOrNull() ?: return
        val subscription = current ?: return
        if (state.dialog != SubscriptionDetailsDialog.CONFIRM_CANCEL || !canAct(state)) return
        interaction.update { it.copy(dialog = null) }
        val destination = findStoreDestinationOrNull(subscription) ?: return
        openPage(destination) {
            trackEvent(
                name = AnalyticsEventNames.SUBSCRIPTION_CANCEL_CONFIRMED,
                params = mapOf(AnalyticsParams.STORE to subscription.status.store.toAnalyticsKey()),
            )
        }
    }

    private fun keepPro() {
        val state = loadedOrNull() ?: return
        if (state.dialog != SubscriptionDetailsDialog.CONFIRM_CANCEL) return
        trackEvent(
            name = AnalyticsEventNames.SUBSCRIPTION_CANCEL_KEPT,
            params = mapOf(AnalyticsParams.SUBSCRIPTION_PLAN to state.planType.toAnalyticsKey()),
        )
        closeDialog()
    }

    private fun dismissDialog() {
        val dialog = loadedOrNull()?.dialog ?: return
        trackEvent(
            name = AnalyticsEventNames.SUBSCRIPTION_CONFIRMATION_DISMISSED,
            params = mapOf(AnalyticsParams.CONFIRMATION to dialog.name.lowercase()),
        )
        closeDialog()
    }

    private fun closeDialog() {
        interaction.update { it.copy(dialog = null) }
    }

    /*
     * Why: a subscription can only be changed where it was bought. Google Play has a page per subscription, Apple a
     * sheet the app presents, and the website a customer portal that only RevenueCat can hand out.
     */
    private fun openManagePage() {
        val subscription = current ?: return
        val state = loadedOrNull() ?: return
        if (!state.hasManagePage || !canAct(state)) return
        val destination = findStoreDestinationOrNull(subscription) ?: return
        openPage(destination) {
            trackEvent(
                name = AnalyticsEventNames.SUBSCRIPTION_MANAGE_CLICKED,
                params = mapOf(AnalyticsParams.STORE to subscription.status.store.toAnalyticsKey()),
            )
        }
    }

    private fun findStoreDestinationOrNull(subscription: CurrentSubscription): SubscriptionDetailsUiAction? {
        val status = subscription.status
        return when (status.store) {
            PurchaseStore.PLAY_STORE -> SubscriptionDetailsUiAction.OpenLink(buildPlaySubscriptionUrl(status))

            PurchaseStore.APP_STORE -> SubscriptionDetailsUiAction.OpenAppleSubscriptions.takeIf {
                subscription.management == SubscriptionManagement.IN_APP ||
                    subscription.management == SubscriptionManagement.APP_STORE_OTHER_APP
            }

            PurchaseStore.WEB -> status.managementUrl?.let(SubscriptionDetailsUiAction::OpenLink)

            null -> null
        }
    }

    // Why: with the plan's subscription ID Google Play opens that subscription's page, and its list without it.
    private fun buildPlaySubscriptionUrl(status: SubscriptionStatus.Pro): String {
        val subscriptionId = status.productIdentifier.substringBefore(PLAY_BASE_PLAN_SEPARATOR)
        return "$PLAY_SUBSCRIPTIONS_URL?sku=$subscriptionId&package=$PLAY_PACKAGE_NAME"
    }

    // Why: the tap is tracked only when the page really opens, so a repeat inside the guard counts once.
    private fun openPage(
        action: SubscriptionDetailsUiAction,
        onOpen: () -> Unit,
    ) {
        if (openPageJob?.isActive == true) return
        onOpen()
        openPageJob = viewModelScope.launch {
            uiAction.emit(action)
            delay(openPageRepeatGuard)
        }
    }

    private fun ProPlanType.toAnalyticsKey(): String = name.lowercase()

    private fun PurchaseStore?.toAnalyticsKey(): String = this?.name?.lowercase() ?: GRANTED_STORE

    private companion object {
        const val PLAY_SUBSCRIPTIONS_URL = "https://play.google.com/store/account/subscriptions"
        const val PLAY_PACKAGE_NAME = "com.quare.bibleplanner"
        const val PLAY_BASE_PLAN_SEPARATOR = ':'
        const val MONTHS_IN_YEAR = 12
        const val PERCENT = 100
        const val RESULT_CANCELED = "canceled"
        const val RESULT_FAILED = "failed"
        const val GRANTED_STORE = "none"
    }
}
