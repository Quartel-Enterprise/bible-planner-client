package com.quare.bibleplanner.windows.bridge.di

import androidx.navigation3.runtime.NavKey
import com.quare.bibleplanner.core.presentation.bridge.ViewModelHolder
import com.quare.bibleplanner.feature.day.presentation.viewmodel.DayViewModel
import com.quare.bibleplanner.windows.bridge.screen.BridgeScreen
import com.quare.bibleplanner.windows.bridge.screen.ViewModelBridgeScreen
import com.quare.bibleplanner.windows.bridge.screen.day.DayAction
import com.quare.bibleplanner.windows.bridge.screen.day.DayEvent
import com.quare.bibleplanner.windows.bridge.screen.day.DayMapper
import com.quare.bibleplanner.windows.bridge.screen.day.DayScreenState
import kotlinx.serialization.json.Json
import org.koin.core.Koin
import org.koin.core.parameter.parametersOf

internal fun createDayScreen(
    koin: Koin,
    json: Json,
    route: NavKey,
): BridgeScreen {
    val holder = ViewModelHolder(DayViewModel::class) { koin.get { parametersOf(route) } }
    val viewModel = holder.viewModel
    val mapper = DayMapper()
    return ViewModelBridgeScreen(
        stateWatcher = viewModel.stateWatcher,
        encodeState = { state -> json.encodeToJsonElement(DayScreenState.serializer(), mapper.mapState(state)) },
        watchActions = { onAction ->
            viewModel.actionWatcher.observe { action ->
                onAction(json.encodeToJsonElement(DayAction.serializer(), mapper.mapAction(action)))
            }
        },
        handleEvent = { event ->
            mapper
                .mapEvent(
                    event = json.decodeFromJsonElement(DayEvent.serializer(), event),
                    state = viewModel.uiState.value,
                ).forEach(viewModel::onEvent)
        },
        clear = holder::clear,
    )
}
