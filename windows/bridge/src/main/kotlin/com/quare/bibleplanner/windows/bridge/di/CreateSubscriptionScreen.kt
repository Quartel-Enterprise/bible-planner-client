package com.quare.bibleplanner.windows.bridge.di

import com.quare.bibleplanner.core.presentation.bridge.ViewModelHolder
import com.quare.bibleplanner.feature.subscriptiondetails.presentation.viewmodel.SubscriptionDetailsViewModel
import com.quare.bibleplanner.windows.bridge.screen.BridgeScreen
import com.quare.bibleplanner.windows.bridge.screen.ViewModelBridgeScreen
import com.quare.bibleplanner.windows.bridge.screen.help.LinkAction
import com.quare.bibleplanner.windows.bridge.screen.subscription.SubscriptionEvent
import com.quare.bibleplanner.windows.bridge.screen.subscription.SubscriptionMapper
import com.quare.bibleplanner.windows.bridge.screen.subscription.SubscriptionState
import kotlinx.serialization.json.Json
import org.koin.core.Koin

private val mapper = SubscriptionMapper()

internal fun createSubscriptionScreen(
    koin: Koin,
    json: Json,
): BridgeScreen {
    val holder = ViewModelHolder(SubscriptionDetailsViewModel::class) { koin.get() }
    val viewModel = holder.viewModel
    return ViewModelBridgeScreen(
        stateWatcher = viewModel.stateWatcher,
        encodeState = { state -> json.encodeToJsonElement(SubscriptionState.serializer(), mapper.mapState(state)) },
        watchActions = { onAction ->
            viewModel.actionWatcher.observe { action ->
                mapper.mapActionOrNull(action)?.let { link ->
                    onAction(json.encodeToJsonElement(LinkAction.serializer(), link))
                }
            }
        },
        handleEvent = { event ->
            viewModel.onEvent(
                mapper.mapEvent(
                    event = json.decodeFromJsonElement(SubscriptionEvent.serializer(), event),
                    state = viewModel.uiState.value,
                ),
            )
        },
        clear = holder::clear,
    )
}
