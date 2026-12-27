package com.quare.bibleplanner.windows.bridge.di

import androidx.lifecycle.viewModelScope
import com.quare.bibleplanner.core.model.route.PaywallNavRoute
import com.quare.bibleplanner.core.presentation.bridge.FlowWatcher
import com.quare.bibleplanner.core.presentation.bridge.ViewModelHolder
import com.quare.bibleplanner.feature.congrats.presentation.viewmodel.CongratsViewModel
import com.quare.bibleplanner.feature.paywall.presentation.viewmodel.PaywallViewModel
import com.quare.bibleplanner.windows.bridge.screen.BridgeScreen
import com.quare.bibleplanner.windows.bridge.screen.ViewModelBridgeScreen
import com.quare.bibleplanner.windows.bridge.screen.dialog.ConfirmationEvent
import com.quare.bibleplanner.windows.bridge.screen.dialog.DialogMapper
import com.quare.bibleplanner.windows.bridge.screen.paywall.CheckoutPages
import com.quare.bibleplanner.windows.bridge.screen.paywall.PaywallAction
import com.quare.bibleplanner.windows.bridge.screen.paywall.PaywallEvent
import com.quare.bibleplanner.windows.bridge.screen.paywall.PaywallMapper
import com.quare.bibleplanner.windows.bridge.screen.paywall.PaywallState
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.merge
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import org.koin.core.Koin
import org.koin.core.parameter.parametersOf

private val mapper = PaywallMapper()
private val dialogMapper = DialogMapper()

internal fun createPaywallScreen(
    koin: Koin,
    json: Json,
    route: PaywallNavRoute,
): BridgeScreen {
    val holder = ViewModelHolder(PaywallViewModel::class) { koin.get { parametersOf(route) } }
    val viewModel = holder.viewModel
    return ViewModelBridgeScreen(
        stateWatcher = viewModel.stateWatcher,
        encodeState = { state -> json.encodeToJsonElement(PaywallState.serializer(), mapper.mapState(state)) },
        watchActions = { onAction ->
            FlowWatcher(
                flow = merge(viewModel.uiAction.map(mapper::mapAction), koin.get<CheckoutPages>().pages),
                scope = viewModel.viewModelScope,
            ).observe { action -> onAction(json.encodeToJsonElement(PaywallAction.serializer(), action)) }
        },
        handleEvent = { event ->
            viewModel.onEvent(mapper.mapEvent(json.decodeFromJsonElement(PaywallEvent.serializer(), event)))
        },
        clear = holder::clear,
    )
}

internal fun createCongratsScreen(
    koin: Koin,
    json: Json,
): BridgeScreen {
    val holder = ViewModelHolder(CongratsViewModel::class) { koin.get() }
    return ViewModelBridgeScreen(
        stateWatcher = FlowWatcher(
            flow = flowOf(Unit),
            scope = holder.viewModel.viewModelScope,
        ),
        encodeState = { JsonObject(emptyMap()) },
        watchActions = {},
        handleEvent = { event ->
            holder.viewModel.onEvent(
                dialogMapper.mapCongratsEvent(json.decodeFromJsonElement(ConfirmationEvent.serializer(), event)),
            )
        },
        clear = holder::clear,
    )
}
