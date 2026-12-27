package com.quare.bibleplanner.windows.bridge.di

import com.quare.bibleplanner.core.presentation.bridge.FlowWatcher
import com.quare.bibleplanner.windows.bridge.screen.BridgeScreen
import com.quare.bibleplanner.windows.bridge.screen.ViewModelBridgeScreen
import com.quare.bibleplanner.windows.bridge.screen.audio.AudioCommand
import com.quare.bibleplanner.windows.bridge.screen.audio.AudioCommandQueue
import com.quare.bibleplanner.windows.bridge.screen.audio.AudioEvent
import com.quare.bibleplanner.windows.bridge.screen.audio.HandleAudioEvent
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.flowOf
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import org.koin.core.Koin

// Why: open while the app is. Its actions are commands to Windows' player, in order, so it has no state to draw.
internal fun createAudioScreen(
    koin: Koin,
    json: Json,
): BridgeScreen {
    val scope = MainScope()
    val handleAudioEvent = HandleAudioEvent(
        player = koin.get(),
        mediaSession = koin.get(),
    )
    val commandWatcher = FlowWatcher(
        flow = koin.get<AudioCommandQueue>().commands,
        scope = scope,
    )
    return ViewModelBridgeScreen(
        stateWatcher = FlowWatcher(
            flow = flowOf(Unit),
            scope = scope,
        ),
        encodeState = { JsonObject(emptyMap()) },
        watchActions = { onAction ->
            commandWatcher.observe { command ->
                onAction(json.encodeToJsonElement(AudioCommand.serializer(), command))
            }
        },
        handleEvent = { event -> handleAudioEvent(json.decodeFromJsonElement(AudioEvent.serializer(), event)) },
        clear = scope::cancel,
    )
}
