package com.quare.bibleplanner.feature.paywall.presentation.viewmodel

import androidx.lifecycle.viewModelScope
import com.quare.bibleplanner.core.model.Navigator
import com.quare.bibleplanner.core.model.legal.LegalPage
import com.quare.bibleplanner.core.model.loginwarning.LoginWarningReason
import com.quare.bibleplanner.core.model.route.CongratsNavRoute
import com.quare.bibleplanner.core.model.route.LegalDocumentNavRoute
import com.quare.bibleplanner.core.model.route.LoginWarningNavRoute
import com.quare.bibleplanner.core.model.route.PaywallNavRoute
import com.quare.bibleplanner.core.presentation.TrackedViewModel
import com.quare.bibleplanner.core.presentation.bridge.FlowWatcher
import com.quare.bibleplanner.core.prostatus.domain.usecase.ObserveIsProUser
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsEventNames
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsParams
import com.quare.bibleplanner.core.provider.analytics.domain.usecase.TrackEvent
import com.quare.bibleplanner.core.provider.billing.domain.model.CheckoutKind
import com.quare.bibleplanner.core.provider.billing.domain.model.store.StorePackage
import com.quare.bibleplanner.core.provider.billing.domain.usecase.GetPurchaseResultUseCase
import com.quare.bibleplanner.core.provider.billing.domain.usecase.GetRestorePurchaseResultUseCase
import com.quare.bibleplanner.core.provider.billing.domain.usecase.ReopenCheckout
import com.quare.bibleplanner.core.provider.billing.domain.usecase.TrackCustomPaywallImpression
import com.quare.bibleplanner.core.provider.platform.Platform
import com.quare.bibleplanner.core.provider.platform.isApple
import com.quare.bibleplanner.core.user.domain.usecase.GetAuthenticatedUserId
import com.quare.bibleplanner.feature.paywall.domain.model.SubscriptionPlanType
import com.quare.bibleplanner.feature.paywall.presentation.factory.PaywallUiStateFactory
import com.quare.bibleplanner.feature.paywall.presentation.mapper.PaywallAnalyticsReasonMapper
import com.quare.bibleplanner.feature.paywall.presentation.mapper.PaywallExceptionMapper
import com.quare.bibleplanner.feature.paywall.presentation.model.PaywallBillingOperation
import com.quare.bibleplanner.feature.paywall.presentation.model.PaywallLegalLink
import com.quare.bibleplanner.feature.paywall.presentation.model.PaywallUiAction
import com.quare.bibleplanner.feature.paywall.presentation.model.PaywallUiEvent
import com.quare.bibleplanner.feature.paywall.presentation.model.PaywallUiState
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.time.Duration.Companion.seconds

class PaywallViewModel internal constructor(
    private val getPurchaseResultUseCase: GetPurchaseResultUseCase,
    private val getRestorePurchaseResultUseCase: GetRestorePurchaseResultUseCase,
    private val reopenCheckoutUseCase: ReopenCheckout,
    private val getAuthenticatedUserId: GetAuthenticatedUserId,
    private val exceptionMapper: PaywallExceptionMapper,
    private val analyticsReasonMapper: PaywallAnalyticsReasonMapper,
    private val observeIsProUser: ObserveIsProUser,
    private val navigator: Navigator,
    private val factory: PaywallUiStateFactory,
    private val route: PaywallNavRoute,
    val platform: Platform,
    checkoutKind: CheckoutKind,
    trackCustomPaywallImpression: TrackCustomPaywallImpression,
    trackEvent: TrackEvent,
) : TrackedViewModel<PaywallUiEvent>(trackEvent) {
    val uiState: StateFlow<PaywallUiState>
        field = MutableStateFlow<PaywallUiState>(PaywallUiState.Loading)

    val uiAction: SharedFlow<PaywallUiAction>
        field = MutableSharedFlow<PaywallUiAction>()

    // Why: SwiftUI can't collect a Flow; it observes the screen through these, built only when it asks for them.
    val stateWatcher: FlowWatcher<PaywallUiState> by lazy { FlowWatcher(uiState, viewModelScope) }

    val actionWatcher: FlowWatcher<PaywallUiAction> by lazy { FlowWatcher(uiAction, viewModelScope) }

    // Why: the web (and the jvm target) pay through a browser checkout (Stripe); the apps pay in their store's sheet.
    private val isBrowserCheckout: Boolean = checkoutKind == CheckoutKind.BROWSER_TAB

    private val storeName: String = when {
        isBrowserCheckout -> BROWSER_CHECKOUT_STORE_NAME
        platform.isApple() -> APP_STORE_NAME
        else -> PLAY_STORE_NAME
    }

    private val store: String = when {
        isBrowserCheckout && platform is Platform.Web -> WEB
        isBrowserCheckout -> DESKTOP
        platform.isApple() -> APP_STORE
        else -> PLAY_STORE
    }

    private var storePackages: List<StorePackage> = emptyList()

    // Why: a purchase or restore that worked opens congrats itself; one that failed leaves a later Pro to close the paywall.
    private var purchaseInitiated = false

    // Why: billingOperation is set only after the suspending login check, so a second tap in between would start twice.
    private var billingJob: Job? = null

    // Why: a second tap on a legal link while the first page opens would open it twice.
    private var legalLinkJob: Job? = null
    private val linkRepeatGuard = 1.seconds

    private var pendingCheckout: PendingCheckout? = null
    private var reopenCheckoutJob: Job? = null

    init {
        trackEvent(
            name = AnalyticsEventNames.PAYWALL_VIEWED,
            params = mapOf(AnalyticsParams.SOURCE to route.source.key),
        )
        trackCustomPaywallImpression()
        loadPlans()
        observeProStatus()
    }

    // Why: Loading is set before the launch so a second retry is refused even where the launch is not immediate.
    private fun loadPlans() {
        uiState.update { PaywallUiState.Loading }
        viewModelScope.launch {
            val initializationResult = factory.create(
                storeName = storeName,
                source = route.source,
            )
            storePackages = initializationResult.storePackages
            uiState.update { initializationResult.uiState }
        }
    }

    private fun observeProStatus() {
        viewModelScope.launch {
            observeIsProUser()
                .drop(1)
                .filter { it }
                .collect {
                    if (!purchaseInitiated) {
                        // Why: a legal text opened from the paywall may cover it, and stays open.
                        navigator.close(route)
                    }
                }
        }
    }

    private suspend fun ensureLoggedIn(): Boolean {
        if (getAuthenticatedUserId() != null) return true
        navigator.navigate(LoginWarningNavRoute(LoginWarningReason.Purchase.key))
        return false
    }

    override fun handleEvent(event: PaywallUiEvent) {
        when (event) {
            PaywallUiEvent.OnBackClick -> {
                trackEvent(
                    name = AnalyticsEventNames.PAYWALL_DISMISSED,
                    params = getSelectedPlanParams(),
                )
                viewModelScope.launch {
                    navigator.navigateBack()
                }
            }

            PaywallUiEvent.OnStartProJourneyClick -> launchBillingJob {
                if (!ensureLoggedIn()) return@launchBillingJob
                val currentState = uiState.value

                if (currentState is PaywallUiState.Success) {
                    if (currentState.isPurchasing) return@launchBillingJob

                    val selectedPlan =
                        currentState.subscriptionPlans.firstOrNull { it.isSelected } ?: return@launchBillingJob

                    val packageToPurchase = storePackages.find {
                        val pkgType = it.type
                        val planType = selectedPlan.type

                        (pkgType.name == "MONTHLY" && planType.name == "Monthly") ||
                            (pkgType.name == "ANNUAL" && planType.name == "Annual")
                    }

                    if (packageToPurchase != null) {
                        purchaseInitiated = true
                        trackPurchaseEvent(
                            name = AnalyticsEventNames.PURCHASE_STARTED,
                            plan = selectedPlan.type,
                            storePackage = packageToPurchase,
                        )
                        pendingCheckout = PendingCheckout(
                            plan = selectedPlan.type,
                            storePackage = packageToPurchase,
                        )
                        setBillingOperation(PaywallBillingOperation.PURCHASE)

                        getPurchaseResultUseCase(packageToPurchase)
                            .also { forgetPendingCheckout() }
                            .onSuccess {
                                trackPurchaseEvent(
                                    name = AnalyticsEventNames.PURCHASE_COMPLETED,
                                    plan = selectedPlan.type,
                                    storePackage = packageToPurchase,
                                )
                                setBillingOperation(null)
                                navigator.navigateReplacingTop(CongratsNavRoute)
                            }.onFailure { error ->
                                purchaseInitiated = false
                                trackEvent(
                                    name = AnalyticsEventNames.PURCHASE_FAILED,
                                    params = mapOf(
                                        AnalyticsParams.REASON to analyticsReasonMapper.map(error),
                                        AnalyticsParams.SUBSCRIPTION_PLAN to selectedPlan.type.toAnalyticsValue(),
                                        AnalyticsParams.STORE to store,
                                    ),
                                )
                                setBillingOperation(null)
                                uiAction.emit(
                                    PaywallUiAction.ShowError(
                                        error = exceptionMapper.map(error),
                                        storeName = storeName,
                                    ),
                                )
                            }
                    }
                }
            }

            is PaywallUiEvent.OnPlanSelected -> {
                if (getSelectedPlanType() != event.planType) {
                    trackEvent(
                        name = AnalyticsEventNames.PAYWALL_PLAN_SELECTED,
                        params = mapOf(AnalyticsParams.SUBSCRIPTION_PLAN to event.planType.toAnalyticsValue()),
                    )
                }
                uiState.update { currentState ->
                    if (currentState is PaywallUiState.Success) {
                        currentState.copy(
                            subscriptionPlans = currentState.subscriptionPlans.map { plan ->
                                plan.copy(isSelected = plan.type == event.planType)
                            },
                        )
                    } else {
                        currentState
                    }
                }
            }

            // Why: only the error state offers the retry, and a retry while the plans load would load them twice.
            PaywallUiEvent.OnRetryClick -> if (uiState.value == PaywallUiState.Error) {
                trackEvent(
                    name = AnalyticsEventNames.PAYWALL_RETRY_CLICKED,
                    params = emptyMap(),
                )
                loadPlans()
            }

            is PaywallUiEvent.OnLegalLinkClick -> openLegalLink(event.link)

            PaywallUiEvent.OnReopenCheckoutClick -> reopenCheckout()

            PaywallUiEvent.OnRestorePurchases -> launchBillingJob {
                if (!ensureLoggedIn()) return@launchBillingJob
                purchaseInitiated = true
                setBillingOperation(PaywallBillingOperation.RESTORE)

                getRestorePurchaseResultUseCase()
                    .onSuccess {
                        trackEvent(
                            name = AnalyticsEventNames.RESTORE_COMPLETED,
                            params = mapOf(AnalyticsParams.STORE to store),
                        )
                        setBillingOperation(null)
                        navigator.navigateReplacingTop(CongratsNavRoute)
                    }.onFailure { error ->
                        purchaseInitiated = false
                        trackEvent(
                            name = AnalyticsEventNames.RESTORE_FAILED,
                            params = mapOf(
                                AnalyticsParams.REASON to analyticsReasonMapper.map(error),
                                AnalyticsParams.STORE to store,
                            ),
                        )
                        setBillingOperation(null)
                        uiAction.emit(
                            PaywallUiAction.ShowError(
                                error = exceptionMapper.map(error),
                                storeName = storeName,
                            ),
                        )
                    }
            }
        }
    }

    /*
     * Why: the app draws the legal texts itself, over the paywall, and the web opens the site's pages. Not while a
     * purchase or a restore runs in the app: its congrats or its error belong on screen, and a text would cover them.
     */
    private fun openLegalLink(link: PaywallLegalLink) {
        if (platform != Platform.Web && billingJob?.isActive == true) return
        legalLinkJob = launchUnlessRepeated(legalLinkJob) {
            trackEvent(
                name = AnalyticsEventNames.PAYWALL_LEGAL_LINK_CLICKED,
                params = mapOf(AnalyticsParams.OPTION to link.name.lowercase()),
            )
            val page = link.toPage()
            if (platform == Platform.Web) {
                uiAction.emit(PaywallUiAction.OpenLink(page.url))
            } else {
                navigator.navigate(
                    LegalDocumentNavRoute(
                        page = page,
                        anchor = null,
                    ),
                )
            }
        }
    }

    private fun PaywallLegalLink.toPage(): LegalPage = when (this) {
        PaywallLegalLink.TERMS_OF_SERVICE -> LegalPage.TERMS_OF_SERVICE
        PaywallLegalLink.PRIVACY_POLICY -> LegalPage.PRIVACY_POLICY
    }

    // Why: a second tap while the first one is still opening its page would open it twice.
    private fun launchUnlessRepeated(
        running: Job?,
        open: suspend () -> Unit,
    ): Job? = if (running?.isActive == true) {
        running
    } else {
        viewModelScope.launch {
            open()
            delay(linkRepeatGuard)
        }
    }

    /*
     * Why: only a purchase still waiting on a browser checkout has something to open again (a store's own purchase
     * sheet has not), and a second tap would open it twice. pendingCheckout is set only while that purchase waits.
     */
    private fun reopenCheckout() {
        if (!isBrowserCheckout) return
        val checkout = pendingCheckout ?: return
        reopenCheckoutJob = launchUnlessRepeated(reopenCheckoutJob) {
            reopenCheckoutUseCase(checkout.storePackage)
                .onSuccess {
                    trackEvent(
                        name = AnalyticsEventNames.PAYWALL_CHECKOUT_REOPENED,
                        params = mapOf(
                            AnalyticsParams.SUBSCRIPTION_PLAN to checkout.plan.toAnalyticsValue(),
                            AnalyticsParams.STORE to store,
                        ),
                    )
                }.onFailure { error ->
                    uiAction.emit(
                        PaywallUiAction.ShowError(
                            error = exceptionMapper.map(error),
                            storeName = storeName,
                        ),
                    )
                }
        }
    }

    // Why: a reopen still on its way when the purchase settles would open a checkout nobody is waiting for.
    private fun forgetPendingCheckout() {
        pendingCheckout = null
        reopenCheckoutJob?.cancel()
        reopenCheckoutJob = null
    }

    /*
     * Why: applied to the state as it is now, not to the one read before the operation started, so a plan picked
     * while it ran is kept.
     */
    private fun setBillingOperation(operation: PaywallBillingOperation?) {
        uiState.update { state ->
            (state as? PaywallUiState.Success)?.copy(billingOperation = operation) ?: state
        }
    }

    private fun launchBillingJob(block: suspend () -> Unit) {
        if (billingJob?.isActive == true) return
        billingJob = viewModelScope.launch { block() }
    }

    private fun trackPurchaseEvent(
        name: String,
        plan: SubscriptionPlanType,
        storePackage: StorePackage,
    ) {
        trackEvent(
            name = name,
            params = mapOf(
                AnalyticsParams.SUBSCRIPTION_PLAN to plan.toAnalyticsValue(),
                AnalyticsParams.PACKAGE_ID to storePackage.identifier,
                AnalyticsParams.PRICE to storePackage.priceString,
                AnalyticsParams.STORE to store,
            ),
        )
    }

    private fun getSelectedPlanParams(): Map<String, Any> = getSelectedPlanType()
        ?.let { mapOf(AnalyticsParams.SUBSCRIPTION_PLAN to it.toAnalyticsValue()) }
        .orEmpty()

    private fun getSelectedPlanType(): SubscriptionPlanType? = (uiState.value as? PaywallUiState.Success)
        ?.subscriptionPlans
        ?.firstOrNull { it.isSelected }
        ?.type

    private fun SubscriptionPlanType.toAnalyticsValue(): String = name.lowercase()

    private data class PendingCheckout(
        val plan: SubscriptionPlanType,
        val storePackage: StorePackage,
    )

    private companion object {
        const val APP_STORE = "app_store"
        const val PLAY_STORE = "play_store"
        const val DESKTOP = "desktop"
        const val WEB = "web"
        const val APP_STORE_NAME = "App Store"
        const val PLAY_STORE_NAME = "Google Play Store"
        const val BROWSER_CHECKOUT_STORE_NAME = "Stripe"
    }
}
