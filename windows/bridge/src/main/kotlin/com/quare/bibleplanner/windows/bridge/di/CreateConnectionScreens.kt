package com.quare.bibleplanner.windows.bridge.di

import androidx.lifecycle.viewModelScope
import com.quare.bibleplanner.core.connection.domain.usecase.ObserveConnectionFixed
import com.quare.bibleplanner.core.model.Navigator
import com.quare.bibleplanner.core.model.route.ConnectionTroubleNavRoute
import com.quare.bibleplanner.core.presentation.bridge.ViewModelHolder
import com.quare.bibleplanner.feature.connectiontrouble.presentation.model.ConnectionNoticeUiEvent
import com.quare.bibleplanner.feature.connectiontrouble.presentation.viewmodel.ConnectionNoticeViewModel
import com.quare.bibleplanner.feature.connectiontrouble.presentation.viewmodel.ConnectionTroubleViewModel
import com.quare.bibleplanner.windows.bridge.screen.BridgeScreen
import com.quare.bibleplanner.windows.bridge.screen.ViewModelBridgeScreen
import com.quare.bibleplanner.windows.bridge.screen.connection.ConnectionAction
import com.quare.bibleplanner.windows.bridge.screen.connection.ConnectionEvent
import com.quare.bibleplanner.windows.bridge.screen.connection.ConnectionMapper
import com.quare.bibleplanner.windows.bridge.screen.connection.ConnectionState
import com.quare.bibleplanner.windows.bridge.screen.connection.ConnectionTroubleAction
import com.quare.bibleplanner.windows.bridge.screen.connection.ConnectionTroubleEvent
import com.quare.bibleplanner.windows.bridge.screen.connection.ConnectionTroubleState
import com.quare.bibleplanner.windows.bridge.screen.connection.FixWatches
import com.quare.bibleplanner.windows.bridge.screen.connection.toShared
import kotlinx.serialization.json.Json
import org.koin.core.Koin
import org.koin.core.parameter.parametersOf

private val mapper = ConnectionMapper()

// Why: open while the app is, for the notice and for the failures of every page.
internal fun createConnectionScreen(
    koin: Koin,
    json: Json,
): BridgeScreen {
    val holder = ViewModelHolder(ConnectionNoticeViewModel::class) { koin.get() }
    val viewModel = holder.viewModel
    val observeConnectionFixed = koin.get<ObserveConnectionFixed>()
    val navigator = koin.get<Navigator>()
    var watches: FixWatches? = null
    return ViewModelBridgeScreen(
        stateWatcher = viewModel.stateWatcher,
        encodeState = { state -> json.encodeToJsonElement(ConnectionState.serializer(), mapper.mapState(state)) },
        watchActions = { onAction ->
            watches = FixWatches(
                observeConnectionFixed = observeConnectionFixed,
                scope = viewModel.viewModelScope,
                onFixed = { watch ->
                    onAction(json.encodeToJsonElement(ConnectionAction.serializer(), ConnectionAction.Fixed(watch)))
                },
            )
        },
        handleEvent = { payload ->
            when (val event = json.decodeFromJsonElement(ConnectionEvent.serializer(), payload)) {
                is ConnectionEvent.ChangeFailureScreen ->
                    viewModel.onEvent(ConnectionNoticeUiEvent.OnFailureScreenChange(event.isShown))

                ConnectionEvent.Login -> viewModel.onEvent(ConnectionNoticeUiEvent.OnLoginClick)

                ConnectionEvent.Understand -> viewModel.onEvent(ConnectionNoticeUiEvent.OnUnderstandClick)

                is ConnectionEvent.OpenTrouble -> navigator.navigate(
                    ConnectionTroubleNavRoute(causeName = event.cause.toShared().name),
                )

                is ConnectionEvent.Watch -> watches?.start(event)

                is ConnectionEvent.Unwatch -> watches?.stop(event.watch)
            }
        },
        clear = holder::clear,
    )
}

internal fun createConnectionTroubleScreen(
    koin: Koin,
    json: Json,
    route: ConnectionTroubleNavRoute,
): BridgeScreen {
    val holder = ViewModelHolder(ConnectionTroubleViewModel::class) { koin.get { parametersOf(route) } }
    val viewModel = holder.viewModel
    return ViewModelBridgeScreen(
        stateWatcher = viewModel.stateWatcher,
        encodeState = { state ->
            json.encodeToJsonElement(ConnectionTroubleState.serializer(), mapper.mapTrouble(state))
        },
        watchActions = { onAction ->
            viewModel.actionWatcher.observe { action ->
                onAction(
                    json.encodeToJsonElement(ConnectionTroubleAction.serializer(), mapper.mapTroubleAction(action)),
                )
            }
        },
        handleEvent = { payload ->
            val event = json.decodeFromJsonElement(ConnectionTroubleEvent.serializer(), payload)
            viewModel.onEvent(mapper.mapTroubleEvent(event))
        },
        clear = holder::clear,
    )
}
