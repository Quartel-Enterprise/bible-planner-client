package com.quare.bibleplanner.windows.bridge.di

import com.quare.bibleplanner.core.presentation.bridge.ViewModelHolder
import com.quare.bibleplanner.feature.verse.annotations.presentation.viewmodel.AnnotationsViewModel
import com.quare.bibleplanner.windows.bridge.screen.BridgeScreen
import com.quare.bibleplanner.windows.bridge.screen.ViewModelBridgeScreen
import com.quare.bibleplanner.windows.bridge.screen.annotations.AnnotationsAction
import com.quare.bibleplanner.windows.bridge.screen.annotations.AnnotationsEvent
import com.quare.bibleplanner.windows.bridge.screen.annotations.AnnotationsMapper
import com.quare.bibleplanner.windows.bridge.screen.annotations.AnnotationsState
import kotlinx.serialization.json.Json
import org.koin.core.Koin

private val mapper = AnnotationsMapper()

internal fun createAnnotationsScreen(
    koin: Koin,
    json: Json,
): BridgeScreen {
    val holder = ViewModelHolder(AnnotationsViewModel::class) { koin.get() }
    val viewModel = holder.viewModel
    return ViewModelBridgeScreen(
        stateWatcher = viewModel.stateWatcher,
        encodeState = { state ->
            json.encodeToJsonElement(AnnotationsState.serializer(), mapper.mapState(state))
        },
        watchActions = { onAction ->
            viewModel.actionWatcher.observe { action ->
                onAction(json.encodeToJsonElement(AnnotationsAction.serializer(), mapper.mapAction(action)))
            }
        },
        handleEvent = { event ->
            mapper
                .mapEventOrNull(
                    event = json.decodeFromJsonElement(AnnotationsEvent.serializer(), event),
                    state = viewModel.uiState.value,
                )?.let(viewModel::onEvent)
        },
        clear = holder::clear,
    )
}
