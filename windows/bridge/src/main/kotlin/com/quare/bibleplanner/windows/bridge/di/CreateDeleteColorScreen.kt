package com.quare.bibleplanner.windows.bridge.di

import androidx.lifecycle.viewModelScope
import com.quare.bibleplanner.core.model.route.DeleteHighlightColorNavRoute
import com.quare.bibleplanner.core.presentation.bridge.FlowWatcher
import com.quare.bibleplanner.core.presentation.bridge.ViewModelHolder
import com.quare.bibleplanner.feature.read.presentation.deletecolor.DeleteHighlightColorViewModel
import com.quare.bibleplanner.windows.bridge.screen.BridgeScreen
import com.quare.bibleplanner.windows.bridge.screen.ViewModelBridgeScreen
import com.quare.bibleplanner.windows.bridge.screen.verses.DeleteColorAction
import com.quare.bibleplanner.windows.bridge.screen.verses.DeleteColorEvent
import com.quare.bibleplanner.windows.bridge.screen.verses.VersesMapper
import kotlinx.coroutines.flow.flowOf
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import org.koin.core.Koin
import org.koin.core.parameter.parametersOf

private val mapper = VersesMapper()

internal fun createDeleteColorScreen(
    koin: Koin,
    json: Json,
    route: DeleteHighlightColorNavRoute,
): BridgeScreen {
    val holder = ViewModelHolder(DeleteHighlightColorViewModel::class) { koin.get { parametersOf(route) } }
    val viewModel = holder.viewModel
    return ViewModelBridgeScreen(
        stateWatcher = FlowWatcher(
            flow = flowOf(Unit),
            scope = viewModel.viewModelScope,
        ),
        encodeState = { JsonObject(emptyMap()) },
        watchActions = { onAction ->
            viewModel.actionWatcher.observe { action ->
                onAction(json.encodeToJsonElement(DeleteColorAction.serializer(), mapper.mapDeleteColorAction(action)))
            }
        },
        handleEvent = { event ->
            viewModel.onEvent(
                mapper.mapDeleteColorEvent(json.decodeFromJsonElement(DeleteColorEvent.serializer(), event)),
            )
        },
        clear = holder::clear,
    )
}
