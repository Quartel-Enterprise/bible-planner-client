package com.quare.bibleplanner.windows.bridge.di

import com.quare.bibleplanner.core.presentation.bridge.ViewModelHolder
import com.quare.bibleplanner.feature.readingplan.presentation.viewmodel.ReadingPlanViewModel
import com.quare.bibleplanner.windows.bridge.screen.BridgeScreen
import com.quare.bibleplanner.windows.bridge.screen.ViewModelBridgeScreen
import com.quare.bibleplanner.windows.bridge.screen.readingplan.ReadingPlanEvent
import com.quare.bibleplanner.windows.bridge.screen.readingplan.ReadingPlanEventMapper
import com.quare.bibleplanner.windows.bridge.screen.readingplan.ReadingPlanState
import com.quare.bibleplanner.windows.bridge.screen.readingplan.ReadingPlanStateMapper
import kotlinx.serialization.json.Json
import org.koin.core.Koin

internal fun createReadingPlanScreen(
    koin: Koin,
    json: Json,
): BridgeScreen {
    val holder = ViewModelHolder(ReadingPlanViewModel::class) { koin.get() }
    val stateMapper = ReadingPlanStateMapper()
    val eventMapper = ReadingPlanEventMapper()
    return ViewModelBridgeScreen(
        stateWatcher = holder.viewModel.stateWatcher,
        encodeState = { state -> json.encodeToJsonElement(ReadingPlanState.serializer(), stateMapper.map(state)) },
        handleEvent = { event ->
            holder.viewModel.onEvent(eventMapper.map(json.decodeFromJsonElement(ReadingPlanEvent.serializer(), event)))
        },
        clear = holder::clear,
    )
}
