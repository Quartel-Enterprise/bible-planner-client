@file:JsExport

package com.quare.bibleplanner.bridge

import com.quare.bibleplanner.core.presentation.bridge.ViewModelHolder
import com.quare.bibleplanner.feature.paymentfailed.presentation.model.PaymentFailedUiAction
import com.quare.bibleplanner.feature.paymentfailed.presentation.model.PaymentFailedUiEvent
import com.quare.bibleplanner.feature.paymentfailed.presentation.viewmodel.PaymentFailedViewModel
import org.koin.core.parameter.parametersOf
import org.koin.mp.KoinPlatform

/*
 * Why: the alert told once about each renewal that couldn't be charged, a dialog route. What it says comes in its
 * route; the ViewModel hands over the payment's page for React to open, and closes the alert.
 */
class PaymentFailedPresenter(
    route: JsPaymentFailedRoute,
) {
    private val holder = ViewModelHolder(PaymentFailedViewModel::class) {
        KoinPlatform.getKoin().get { parametersOf(route.route) }
    }

    fun observeOpenLink(onOpenLink: (String) -> Unit): JsWatch {
        val watch = holder.viewModel.actionWatcher.observe { action ->
            when (action) {
                is PaymentFailedUiAction.OpenLink -> onOpenLink(action.url)
            }
        }
        return JsWatch(watch::cancel)
    }

    fun handleUpdatePayment() {
        holder.viewModel.onEvent(PaymentFailedUiEvent.OnUpdatePaymentClick)
    }

    fun handleDismiss() {
        holder.viewModel.onEvent(PaymentFailedUiEvent.OnDismiss)
    }

    fun dispose() {
        holder.clear()
    }
}
