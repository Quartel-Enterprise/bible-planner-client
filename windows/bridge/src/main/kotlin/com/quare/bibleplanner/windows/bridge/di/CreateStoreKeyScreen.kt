package com.quare.bibleplanner.windows.bridge.di

import com.quare.bibleplanner.core.presentation.bridge.FlowWatcher
import com.quare.bibleplanner.windows.bridge.appcheck.StoreKeyAnswer
import com.quare.bibleplanner.windows.bridge.appcheck.StoreKeyQueue
import com.quare.bibleplanner.windows.bridge.appcheck.StoreKeyRequest
import com.quare.bibleplanner.windows.bridge.screen.BridgeScreen
import com.quare.bibleplanner.windows.bridge.screen.ViewModelBridgeScreen
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.flowOf
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import org.koin.core.Koin

// Why: open while the app is, as the audio's: its actions ask the app for the Microsoft Store's key, with nothing to draw.
internal fun createStoreKeyScreen(
    koin: Koin,
    json: Json,
): BridgeScreen {
    val scope = MainScope()
    val queue = koin.get<StoreKeyQueue>()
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
                onAction(json.encodeToJsonElement(StoreKeyRequest.serializer(), request))
            }
        },
        handleEvent = { event -> queue.answer(json.decodeFromJsonElement(StoreKeyAnswer.serializer(), event)) },
        clear = scope::cancel,
    )
}
