package com.quare.bibleplanner.windows.bridge.di

import com.quare.bibleplanner.core.model.route.DeleteVersionNavRoute
import com.quare.bibleplanner.core.presentation.bridge.ViewModelHolder
import com.quare.bibleplanner.feature.bibleversion.presentation.BibleVersionViewModel
import com.quare.bibleplanner.feature.bibleversion.presentation.PendingBibleUpdatesViewModel
import com.quare.bibleplanner.feature.deleteversion.presentation.viewmodel.DeleteVersionViewModel
import com.quare.bibleplanner.windows.bridge.screen.BridgeScreen
import com.quare.bibleplanner.windows.bridge.screen.ViewModelBridgeScreen
import com.quare.bibleplanner.windows.bridge.screen.dialog.ConfirmationEvent
import com.quare.bibleplanner.windows.bridge.screen.versions.DeleteVersionState
import com.quare.bibleplanner.windows.bridge.screen.versions.PendingUpdatesEvent
import com.quare.bibleplanner.windows.bridge.screen.versions.PendingUpdatesState
import com.quare.bibleplanner.windows.bridge.screen.versions.VersionsEvent
import com.quare.bibleplanner.windows.bridge.screen.versions.VersionsMapper
import com.quare.bibleplanner.windows.bridge.screen.versions.VersionsState
import kotlinx.serialization.json.Json
import org.koin.core.Koin
import org.koin.core.parameter.parametersOf

private val mapper = VersionsMapper()

internal fun createVersionsScreen(
    koin: Koin,
    json: Json,
): BridgeScreen {
    val holder = ViewModelHolder(BibleVersionViewModel::class) { koin.get() }
    val viewModel = holder.viewModel
    return ViewModelBridgeScreen(
        stateWatcher = viewModel.stateWatcher,
        encodeState = { state -> json.encodeToJsonElement(VersionsState.serializer(), mapper.mapState(state)) },
        watchActions = {},
        handleEvent = { event ->
            mapper
                .mapEventOrNull(
                    event = json.decodeFromJsonElement(VersionsEvent.serializer(), event),
                    state = viewModel.uiState.value,
                )?.let(viewModel::onEvent)
        },
        clear = holder::clear,
    )
}

internal fun createDeleteVersionScreen(
    koin: Koin,
    json: Json,
    route: DeleteVersionNavRoute,
): BridgeScreen {
    val holder = ViewModelHolder(DeleteVersionViewModel::class) { koin.get { parametersOf(route) } }
    return ViewModelBridgeScreen(
        stateWatcher = holder.viewModel.stateWatcher,
        encodeState = { state ->
            json.encodeToJsonElement(DeleteVersionState.serializer(), mapper.mapDeleteState(state))
        },
        watchActions = {},
        handleEvent = { event ->
            holder.viewModel.onEvent(
                mapper.mapDeleteEvent(json.decodeFromJsonElement(ConfirmationEvent.serializer(), event)),
            )
        },
        clear = holder::clear,
    )
}

internal fun createPendingUpdatesScreen(
    koin: Koin,
    json: Json,
): BridgeScreen {
    val holder = ViewModelHolder(PendingBibleUpdatesViewModel::class) { koin.get() }
    return ViewModelBridgeScreen(
        stateWatcher = holder.viewModel.pendingUpdatesWatcher,
        encodeState = { items ->
            json.encodeToJsonElement(PendingUpdatesState.serializer(), mapper.mapPendingUpdates(items))
        },
        watchActions = {},
        handleEvent = { event ->
            holder.viewModel.onEvent(
                mapper.mapPendingUpdatesEvent(json.decodeFromJsonElement(PendingUpdatesEvent.serializer(), event)),
            )
        },
        clear = holder::clear,
    )
}
