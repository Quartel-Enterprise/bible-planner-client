package com.quare.bibleplanner.windows.bridge.di

import androidx.lifecycle.viewModelScope
import com.quare.bibleplanner.core.model.route.PaywallNavRoute
import com.quare.bibleplanner.core.presentation.bridge.FlowWatcher
import com.quare.bibleplanner.core.presentation.bridge.ViewModelHolder
import com.quare.bibleplanner.feature.paywall.presentation.model.PaywallBillingOperation
import com.quare.bibleplanner.feature.paywall.presentation.model.PaywallUiState
import com.quare.bibleplanner.feature.paywall.presentation.viewmodel.PaywallViewModel
import com.quare.bibleplanner.windows.bridge.screen.BridgeScreen
import com.quare.bibleplanner.windows.bridge.screen.ViewModelBridgeScreen
import com.quare.bibleplanner.windows.bridge.screen.paywall.CheckoutPages
import com.quare.bibleplanner.windows.bridge.screen.paywall.PaywallAction
import com.quare.bibleplanner.windows.bridge.screen.paywall.PaywallEvent
import com.quare.bibleplanner.windows.bridge.screen.paywall.PaywallMapper
import com.quare.bibleplanner.windows.bridge.screen.paywall.PaywallState
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.merge
import kotlinx.serialization.json.Json
import org.koin.core.Koin
import org.koin.core.parameter.parametersOf

private val mapper = PaywallMapper()

internal fun createPaywallScreen(
    koin: Koin,
    json: Json,
    route: PaywallNavRoute,
): BridgeScreen {
    val holder = ViewModelHolder(PaywallViewModel::class) { koin.get { parametersOf(route) } }
    val viewModel = holder.viewModel
    // Why: every paywall on the stack hears the checkouts, and only the one buying opened this one.
    val ownCheckoutPages = koin.get<CheckoutPages>().pages.filter {
        (viewModel.uiState.value as? PaywallUiState.Success)?.billingOperation == PaywallBillingOperation.PURCHASE
    }
    return ViewModelBridgeScreen(
        stateWatcher = viewModel.stateWatcher,
        encodeState = { state -> json.encodeToJsonElement(PaywallState.serializer(), mapper.mapState(state)) },
        watchActions = { onAction ->
            FlowWatcher(
                flow = merge(viewModel.uiAction.map(mapper::mapAction), ownCheckoutPages),
                scope = viewModel.viewModelScope,
            ).observe { action -> onAction(json.encodeToJsonElement(PaywallAction.serializer(), action)) }
        },
        handleEvent = { event ->
            viewModel.onEvent(mapper.mapEvent(json.decodeFromJsonElement(PaywallEvent.serializer(), event)))
        },
        clear = holder::clear,
    )
}
