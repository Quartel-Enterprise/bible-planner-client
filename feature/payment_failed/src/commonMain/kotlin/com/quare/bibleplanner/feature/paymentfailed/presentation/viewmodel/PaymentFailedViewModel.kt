package com.quare.bibleplanner.feature.paymentfailed.presentation.viewmodel

import androidx.lifecycle.viewModelScope
import com.quare.bibleplanner.core.model.Navigator
import com.quare.bibleplanner.core.model.route.PaymentFailedNavRoute
import com.quare.bibleplanner.core.model.route.SubscriptionDetailsNavRoute
import com.quare.bibleplanner.core.presentation.TrackedViewModel
import com.quare.bibleplanner.core.presentation.bridge.FlowWatcher
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsEventNames
import com.quare.bibleplanner.core.provider.analytics.domain.usecase.TrackEvent
import com.quare.bibleplanner.core.provider.billing.domain.model.PaymentFailedSource
import com.quare.bibleplanner.core.provider.billing.domain.usecase.GetPaymentPageUrl
import com.quare.bibleplanner.core.provider.billing.domain.usecase.GetSubscriptionStatusFlowUseCase
import com.quare.bibleplanner.core.provider.billing.mapper.toPaymentFailedParams
import com.quare.bibleplanner.feature.paymentfailed.presentation.model.PaymentFailedUiAction
import com.quare.bibleplanner.feature.paymentfailed.presentation.model.PaymentFailedUiEvent
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.dropWhile
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class PaymentFailedViewModel(
    private val route: PaymentFailedNavRoute,
    private val getSubscriptionStatusFlow: GetSubscriptionStatusFlowUseCase,
    private val getPaymentPageUrl: GetPaymentPageUrl,
    private val navigator: Navigator,
    trackEvent: TrackEvent,
) : TrackedViewModel<PaymentFailedUiEvent>(trackEvent) {
    val uiAction: SharedFlow<PaymentFailedUiAction>
        field = MutableSharedFlow<PaymentFailedUiAction>()

    // Why: SwiftUI can't collect a Flow; it observes the screen through this, built only when it asks for it.
    val actionWatcher: FlowWatcher<PaymentFailedUiAction> by lazy { FlowWatcher(uiAction, viewModelScope) }

    // Why: a second tap while the dialog closes would open the page twice, or pop the screen below.
    private var hasLeft = false

    init {
        viewModelScope.launch {
            /*
             * Why: the payment may go through with the notice open. A notice brought back with the back stack starts
             * before the store answers, when nobody has a failed payment yet.
             */
            getSubscriptionStatusFlow()
                .filterNotNull()
                .dropWhile { status -> status.failedPayment == null }
                .first { status -> status.failedPayment == null }
            if (!hasLeft) {
                hasLeft = true
                navigator.close(route)
            }
        }
    }

    override fun handleEvent(event: PaymentFailedUiEvent) {
        if (hasLeft) return
        hasLeft = true
        when (event) {
            PaymentFailedUiEvent.OnUpdatePaymentClick -> updatePayment()
            PaymentFailedUiEvent.OnDismiss -> dismiss()
        }
    }

    private fun updatePayment() {
        viewModelScope.launch {
            val status = getSubscriptionStatusFlow().filterNotNull().first()
            val url = getPaymentPageUrl(status)
            trackEvent(
                name = AnalyticsEventNames.PAYMENT_FAILED_UPDATE_CLICKED,
                params = status.toPaymentFailedParams(PaymentFailedSource.STARTUP),
            )
            if (url == null) {
                navigator.navigateReplacingTop(SubscriptionDetailsNavRoute)
            } else {
                uiAction.emit(PaymentFailedUiAction.OpenLink(url))
                navigator.navigateBackFrom(route)
            }
        }
    }

    private fun dismiss() {
        trackEvent(
            name = AnalyticsEventNames.PAYMENT_FAILED_NOTICE_DISMISSED,
            params = emptyMap(),
        )
        navigator.navigateBackFrom(route)
    }
}
