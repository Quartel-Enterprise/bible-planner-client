package com.quare.bibleplanner.windows.bridge.di

import com.quare.bibleplanner.core.model.route.ReadNavRoute
import com.quare.bibleplanner.core.presentation.bridge.ViewModelHolder
import com.quare.bibleplanner.feature.read.presentation.listening.ReadListeningViewModel
import com.quare.bibleplanner.feature.read.presentation.listening.miniplayer.ListeningMiniPlayerViewModel
import com.quare.bibleplanner.feature.read.presentation.listening.player.ChapterListeningPlayerViewModel
import com.quare.bibleplanner.windows.bridge.screen.BridgeScreen
import com.quare.bibleplanner.windows.bridge.screen.ViewModelBridgeScreen
import com.quare.bibleplanner.windows.bridge.screen.listening.ListeningMapper
import com.quare.bibleplanner.windows.bridge.screen.listening.MiniPlayerAction
import com.quare.bibleplanner.windows.bridge.screen.listening.MiniPlayerEvent
import com.quare.bibleplanner.windows.bridge.screen.listening.MiniPlayerState
import com.quare.bibleplanner.windows.bridge.screen.listening.PlayerEvent
import com.quare.bibleplanner.windows.bridge.screen.listening.PlayerState
import com.quare.bibleplanner.windows.bridge.screen.listening.ReaderListeningEvent
import com.quare.bibleplanner.windows.bridge.screen.listening.ReaderListeningState
import kotlinx.serialization.json.Json
import org.koin.core.Koin
import org.koin.core.parameter.parametersOf

private val mapper = ListeningMapper()

/*
 * Why: open while the app is, and over the reader too: no reader is ever told it shows, so this one never steps aside
 * for a player of the reader's own.
 */
internal fun createMiniPlayerScreen(
    koin: Koin,
    json: Json,
): BridgeScreen {
    val holder = ViewModelHolder(ListeningMiniPlayerViewModel::class) { koin.get() }
    val viewModel = holder.viewModel
    return ViewModelBridgeScreen(
        stateWatcher = viewModel.stateWatcher,
        encodeState = { state ->
            json.encodeToJsonElement(
                serializer = MiniPlayerState.serializer(),
                value = mapper.mapMiniPlayer(state),
            )
        },
        watchActions = { onAction ->
            viewModel.actionWatcher.observe { action ->
                onAction(
                    json.encodeToJsonElement(
                        serializer = MiniPlayerAction.serializer(),
                        value = mapper.mapMiniPlayerAction(action),
                    ),
                )
            }
        },
        handleEvent = { payload ->
            viewModel.onEvent(
                mapper.mapMiniPlayerEvent(
                    json.decodeFromJsonElement(
                        deserializer = MiniPlayerEvent.serializer(),
                        element = payload,
                    ),
                ),
            )
        },
        clear = holder::clear,
    )
}

internal fun createPlayerScreen(
    koin: Koin,
    json: Json,
): BridgeScreen {
    val holder = ViewModelHolder(ChapterListeningPlayerViewModel::class) { koin.get() }
    val viewModel = holder.viewModel
    return ViewModelBridgeScreen(
        stateWatcher = viewModel.stateWatcher,
        encodeState = { state ->
            json.encodeToJsonElement(
                serializer = PlayerState.serializer(),
                value = mapper.mapPlayer(state),
            )
        },
        watchActions = {},
        handleEvent = { payload ->
            viewModel.onEvent(
                mapper.mapPlayerEvent(
                    json.decodeFromJsonElement(
                        deserializer = PlayerEvent.serializer(),
                        element = payload,
                    ),
                ),
            )
        },
        clear = holder::clear,
    )
}

// Why: beside the reader's own screen, with its route. The mini player tells the end of the sleep timer.
internal fun createReaderListeningScreen(
    koin: Koin,
    json: Json,
    route: ReadNavRoute,
): BridgeScreen {
    val holder = ViewModelHolder(ReadListeningViewModel::class) { koin.get { parametersOf(route) } }
    val viewModel = holder.viewModel
    return ViewModelBridgeScreen(
        stateWatcher = viewModel.stateWatcher,
        encodeState = { state ->
            json.encodeToJsonElement(
                serializer = ReaderListeningState.serializer(),
                value = mapper.mapReader(state),
            )
        },
        watchActions = {},
        handleEvent = { payload ->
            viewModel.onEvent(
                mapper.mapReaderEvent(
                    json.decodeFromJsonElement(
                        deserializer = ReaderListeningEvent.serializer(),
                        element = payload,
                    ),
                ),
            )
        },
        clear = holder::clear,
    )
}
