package com.quare.bibleplanner.windows.bridge.di

import com.quare.bibleplanner.core.presentation.bridge.FlowWatcher
import com.quare.bibleplanner.windows.bridge.screen.BridgeScreen
import com.quare.bibleplanner.windows.bridge.screen.ViewModelBridgeScreen
import com.quare.bibleplanner.windows.bridge.screen.cover.CoverEvent
import com.quare.bibleplanner.windows.bridge.screen.cover.CoverState
import com.quare.bibleplanner.windows.bridge.screen.cover.ShownCover
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.cancel
import kotlinx.serialization.json.Json
import org.koin.core.Koin

// Why: one per cover near the screen, and not a part of the lists' states: its files take hundreds of kilobytes.
internal fun createCoverScreen(
    koin: Koin,
    json: Json,
): BridgeScreen {
    val scope = MainScope()
    val shownCover = ShownCover(observeCover = koin.get())
    return ViewModelBridgeScreen(
        stateWatcher = FlowWatcher(
            flow = shownCover.state,
            scope = scope,
        ),
        encodeState = { state -> json.encodeToJsonElement(CoverState.serializer(), state) },
        watchActions = {},
        handleEvent = { event -> shownCover.handle(json.decodeFromJsonElement(CoverEvent.serializer(), event)) },
        clear = scope::cancel,
    )
}
