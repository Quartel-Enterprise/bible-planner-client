package com.quare.bibleplanner.windows.bridge.di

import androidx.lifecycle.viewModelScope
import com.quare.bibleplanner.core.model.route.AddNotesFreeWarningNavRoute
import com.quare.bibleplanner.core.model.route.DeleteNotesRoute
import com.quare.bibleplanner.core.model.route.InAppUpdateNavRoute
import com.quare.bibleplanner.core.model.route.PaywallTeaserNavRoute
import com.quare.bibleplanner.core.presentation.bridge.FlowWatcher
import com.quare.bibleplanner.core.presentation.bridge.ViewModelHolder
import com.quare.bibleplanner.feature.addnotesfreewarning.presentation.viewmodel.AddNotesFreeWarningViewModel
import com.quare.bibleplanner.feature.congrats.presentation.viewmodel.CongratsViewModel
import com.quare.bibleplanner.feature.deletenotes.presentation.viewmodel.DeleteNotesViewModel
import com.quare.bibleplanner.feature.deleteprogress.presentation.viewmodel.DeleteAllProgressViewModel
import com.quare.bibleplanner.feature.editplanstartdate.presentation.viewmodel.EditPlanStartDateViewModel
import com.quare.bibleplanner.feature.inappupdate.presentation.InAppUpdateViewModel
import com.quare.bibleplanner.feature.paywallteaser.presentation.viewmodel.PaywallTeaserViewModel
import com.quare.bibleplanner.windows.bridge.screen.BridgeScreen
import com.quare.bibleplanner.windows.bridge.screen.ViewModelBridgeScreen
import com.quare.bibleplanner.windows.bridge.screen.dialog.ConfirmationEvent
import com.quare.bibleplanner.windows.bridge.screen.dialog.DeleteProgressState
import com.quare.bibleplanner.windows.bridge.screen.dialog.DialogMapper
import com.quare.bibleplanner.windows.bridge.screen.dialog.ErrorAction
import com.quare.bibleplanner.windows.bridge.screen.dialog.InAppUpdateState
import com.quare.bibleplanner.windows.bridge.screen.dialog.NotesLimitState
import com.quare.bibleplanner.windows.bridge.screen.dialog.ProLimitState
import com.quare.bibleplanner.windows.bridge.screen.dialog.StartDateEvent
import com.quare.bibleplanner.windows.bridge.screen.dialog.StartDateState
import kotlinx.coroutines.flow.flowOf
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import org.koin.core.Koin
import org.koin.core.parameter.parametersOf

private val mapper = DialogMapper()

internal fun createStartDateScreen(
    koin: Koin,
    json: Json,
): BridgeScreen {
    val holder = ViewModelHolder(EditPlanStartDateViewModel::class) { koin.get() }
    return ViewModelBridgeScreen(
        stateWatcher = holder.viewModel.stateWatcher,
        encodeState = { state -> json.encodeToJsonElement(StartDateState.serializer(), mapper.mapStartDate(state)) },
        watchActions = {},
        handleEvent = { event ->
            holder.viewModel.onEvent(
                mapper.mapStartDateEvent(json.decodeFromJsonElement(StartDateEvent.serializer(), event)),
            )
        },
        clear = holder::clear,
    )
}

internal fun createDeleteProgressScreen(
    koin: Koin,
    json: Json,
): BridgeScreen {
    val holder = ViewModelHolder(DeleteAllProgressViewModel::class) { koin.get() }
    return ViewModelBridgeScreen(
        stateWatcher = holder.viewModel.stateWatcher,
        encodeState = { state ->
            json.encodeToJsonElement(DeleteProgressState.serializer(), mapper.mapDeleteProgress(state))
        },
        watchActions = { onAction ->
            holder.viewModel.actionWatcher.observe { action ->
                onAction(json.encodeToJsonElement(ErrorAction.serializer(), mapper.mapDeleteProgressAction(action)))
            }
        },
        handleEvent = { event ->
            holder.viewModel.onEvent(
                mapper.mapDeleteProgressEvent(json.decodeFromJsonElement(ConfirmationEvent.serializer(), event)),
            )
        },
        clear = holder::clear,
    )
}

// Why: a dialog whose ViewModel has no state still says it opened, with an empty one.
internal fun createDeleteNotesScreen(
    koin: Koin,
    json: Json,
    route: DeleteNotesRoute,
): BridgeScreen {
    val holder = ViewModelHolder(DeleteNotesViewModel::class) { koin.get { parametersOf(route) } }
    return ViewModelBridgeScreen(
        stateWatcher = FlowWatcher(
            flow = flowOf(Unit),
            scope = holder.viewModel.viewModelScope,
        ),
        encodeState = { JsonObject(emptyMap()) },
        watchActions = {},
        handleEvent = { event ->
            holder.viewModel.onEvent(
                mapper.mapDeleteNotesEvent(json.decodeFromJsonElement(ConfirmationEvent.serializer(), event)),
            )
        },
        clear = holder::clear,
    )
}

internal fun createNotesLimitScreen(
    koin: Koin,
    json: Json,
    route: AddNotesFreeWarningNavRoute,
): BridgeScreen {
    val holder = ViewModelHolder(AddNotesFreeWarningViewModel::class) { koin.get { parametersOf(route) } }
    return ViewModelBridgeScreen(
        stateWatcher = FlowWatcher(
            flow = flowOf(route),
            scope = holder.viewModel.viewModelScope,
        ),
        encodeState = { shown ->
            json.encodeToJsonElement(NotesLimitState.serializer(), mapper.mapNotesLimit(shown))
        },
        watchActions = {},
        handleEvent = { event ->
            holder.viewModel.onEvent(
                mapper.mapNotesLimitEvent(json.decodeFromJsonElement(ConfirmationEvent.serializer(), event)),
            )
        },
        clear = holder::clear,
    )
}

// Why: something past what is free, which the reason says.
internal fun createProLimitScreen(
    koin: Koin,
    json: Json,
    route: PaywallTeaserNavRoute,
): BridgeScreen {
    val holder = ViewModelHolder(PaywallTeaserViewModel::class) { koin.get { parametersOf(route) } }
    return ViewModelBridgeScreen(
        stateWatcher = FlowWatcher(
            flow = flowOf(ProLimitState(route.reason)),
            scope = holder.viewModel.viewModelScope,
        ),
        encodeState = { state ->
            json.encodeToJsonElement(
                serializer = ProLimitState.serializer(),
                value = state,
            )
        },
        watchActions = {},
        handleEvent = { event ->
            holder.viewModel.onEvent(
                mapper.mapProLimitEvent(json.decodeFromJsonElement(ConfirmationEvent.serializer(), event)),
            )
        },
        clear = holder::clear,
    )
}

internal fun createCongratsScreen(
    koin: Koin,
    json: Json,
): BridgeScreen {
    val holder = ViewModelHolder(CongratsViewModel::class) { koin.get() }
    return ViewModelBridgeScreen(
        stateWatcher = FlowWatcher(
            flow = flowOf(Unit),
            scope = holder.viewModel.viewModelScope,
        ),
        encodeState = { JsonObject(emptyMap()) },
        watchActions = {},
        handleEvent = { event ->
            holder.viewModel.onEvent(
                mapper.mapCongratsEvent(json.decodeFromJsonElement(ConfirmationEvent.serializer(), event)),
            )
        },
        clear = holder::clear,
    )
}

internal fun createInAppUpdateScreen(
    koin: Koin,
    json: Json,
    route: InAppUpdateNavRoute,
): BridgeScreen {
    val holder = ViewModelHolder(InAppUpdateViewModel::class) { koin.get { parametersOf(route) } }
    return ViewModelBridgeScreen(
        stateWatcher = holder.viewModel.stateWatcher,
        encodeState = { state ->
            json.encodeToJsonElement(InAppUpdateState.serializer(), mapper.mapInAppUpdate(state))
        },
        watchActions = {},
        handleEvent = { event ->
            holder.viewModel.onEvent(
                mapper.mapInAppUpdateEvent(json.decodeFromJsonElement(ConfirmationEvent.serializer(), event)),
            )
        },
        clear = holder::clear,
    )
}
