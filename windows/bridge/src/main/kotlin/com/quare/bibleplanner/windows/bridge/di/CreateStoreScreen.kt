package com.quare.bibleplanner.windows.bridge.di

import com.quare.bibleplanner.core.presentation.bridge.FlowWatcher
import com.quare.bibleplanner.windows.bridge.screen.BridgeScreen
import com.quare.bibleplanner.windows.bridge.screen.ViewModelBridgeScreen
import com.quare.bibleplanner.windows.bridge.store.StoreAnswer
import com.quare.bibleplanner.windows.bridge.store.StoreRequest
import com.quare.bibleplanner.windows.bridge.store.StoreRequestQueue
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.flowOf
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import org.koin.core.Koin

// Why: open while the app is, as the audio's: its actions ask the app for what only the Microsoft Store has, with nothing to draw.
internal fun createStoreScreen(
    koin: Koin,
    json: Json,
): BridgeScreen {
    val scope = MainScope()
    val queue = koin.get<StoreRequestQueue>()
    val requestWatcher = FlowWatcher(
        flow = queue.requests,
        scope = scope,
    )
    return ViewModelBridgeScreen(
        stateWatcher = FlowWatcher(
            flow = flowOf(Unit),
            scope = scope,
        ),
        encodeState = { JsonObject(emptyMap()) },
        watchActions = { onAction ->
            requestWatcher.observe { request ->
                onAction(json.encodeToJsonElement(StoreRequest.serializer(), request))
            }
        },
        handleEvent = { event -> queue.answer(json.decodeFromJsonElement(StoreAnswer.serializer(), event)) },
        clear = scope::cancel,
    )
}
