package com.quare.bibleplanner.windows.bridge.di

import com.quare.bibleplanner.core.model.route.BookFinaleNavRoute
import com.quare.bibleplanner.core.presentation.bridge.ViewModelHolder
import com.quare.bibleplanner.feature.bookfinale.presentation.viewmodel.BookFinaleViewModel
import com.quare.bibleplanner.windows.bridge.screen.BridgeScreen
import com.quare.bibleplanner.windows.bridge.screen.ViewModelBridgeScreen
import com.quare.bibleplanner.windows.bridge.screen.bookfinale.BookFinaleEvent
import com.quare.bibleplanner.windows.bridge.screen.bookfinale.BookFinaleMapper
import com.quare.bibleplanner.windows.bridge.screen.bookfinale.BookFinaleState
import kotlinx.serialization.json.Json
import org.koin.core.Koin
import org.koin.core.parameter.parametersOf

private val mapper = BookFinaleMapper()

internal fun createBookFinaleScreen(
    koin: Koin,
    json: Json,
    route: BookFinaleNavRoute,
): BridgeScreen {
    val holder = ViewModelHolder(BookFinaleViewModel::class) { koin.get { parametersOf(route) } }
    val viewModel = holder.viewModel
    return ViewModelBridgeScreen(
        stateWatcher = viewModel.stateWatcher,
        encodeState = { state ->
            json.encodeToJsonElement(
                serializer = BookFinaleState.serializer(),
                value = mapper.mapState(state),
            )
        },
        watchActions = {},
        handleEvent = { payload ->
            val event = json.decodeFromJsonElement(
                deserializer = BookFinaleEvent.serializer(),
                element = payload,
            )
            viewModel.onEvent(mapper.mapEvent(event))
        },
        clear = holder::clear,
    )
}
