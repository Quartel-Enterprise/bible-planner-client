package com.quare.bibleplanner.windows.bridge.di

import com.quare.bibleplanner.core.model.route.ReadNavRoute
import com.quare.bibleplanner.core.presentation.bridge.ViewModelHolder
import com.quare.bibleplanner.feature.read.presentation.ReadViewModel
import com.quare.bibleplanner.feature.read.presentation.appearance.ReaderAppearanceViewModel
import com.quare.bibleplanner.windows.bridge.screen.BridgeScreen
import com.quare.bibleplanner.windows.bridge.screen.ViewModelBridgeScreen
import com.quare.bibleplanner.windows.bridge.screen.reader.AppearanceEvent
import com.quare.bibleplanner.windows.bridge.screen.reader.AppearanceState
import com.quare.bibleplanner.windows.bridge.screen.reader.ReaderEvent
import com.quare.bibleplanner.windows.bridge.screen.reader.ReaderMapper
import com.quare.bibleplanner.windows.bridge.screen.reader.ReaderState
import kotlinx.serialization.json.Json
import org.koin.core.Koin
import org.koin.core.parameter.parametersOf

internal fun createReaderScreen(
    koin: Koin,
    json: Json,
    route: ReadNavRoute,
    mapper: ReaderMapper,
): BridgeScreen {
    val holder = ViewModelHolder(ReadViewModel::class) { koin.get { parametersOf(route) } }
    val viewModel = holder.viewModel
    return ViewModelBridgeScreen(
        stateWatcher = viewModel.stateWatcher,
        encodeState = { state -> json.encodeToJsonElement(ReaderState.serializer(), mapper.mapState(state)) },
        watchActions = {},
        handleEvent = { event ->
            mapper
                .mapEventOrNull(
                    event = json.decodeFromJsonElement(ReaderEvent.serializer(), event),
                    state = viewModel.uiState.value,
                )?.let(viewModel::onEvent)
        },
        clear = holder::clear,
    )
}

internal fun createReaderAppearanceScreen(
    koin: Koin,
    json: Json,
    mapper: ReaderMapper,
): BridgeScreen {
    val holder = ViewModelHolder(ReaderAppearanceViewModel::class) { koin.get() }
    return ViewModelBridgeScreen(
        stateWatcher = holder.viewModel.stateWatcher,
        encodeState = { state -> json.encodeToJsonElement(AppearanceState.serializer(), mapper.mapAppearance(state)) },
        watchActions = {},
        handleEvent = { event ->
            holder.viewModel.onEvent(
                mapper.mapAppearanceEvent(json.decodeFromJsonElement(AppearanceEvent.serializer(), event)),
            )
        },
        clear = holder::clear,
    )
}
