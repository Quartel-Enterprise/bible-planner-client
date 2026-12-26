package com.quare.bibleplanner.windows.bridge.di

import com.quare.bibleplanner.core.presentation.bridge.ViewModelHolder
import com.quare.bibleplanner.feature.books.presentation.viewmodel.BooksViewModel
import com.quare.bibleplanner.windows.bridge.screen.BridgeScreen
import com.quare.bibleplanner.windows.bridge.screen.ViewModelBridgeScreen
import com.quare.bibleplanner.windows.bridge.screen.books.BooksAction
import com.quare.bibleplanner.windows.bridge.screen.books.BooksEvent
import com.quare.bibleplanner.windows.bridge.screen.books.BooksMapper
import com.quare.bibleplanner.windows.bridge.screen.books.BooksState
import kotlinx.serialization.json.Json
import org.koin.core.Koin

internal fun createBooksScreen(
    koin: Koin,
    json: Json,
): BridgeScreen {
    val holder = ViewModelHolder(BooksViewModel::class) { koin.get() }
    val viewModel = holder.viewModel
    val mapper = BooksMapper()
    return ViewModelBridgeScreen(
        stateWatcher = viewModel.stateWatcher,
        encodeState = { state -> json.encodeToJsonElement(BooksState.serializer(), mapper.mapState(state)) },
        watchActions = { onAction ->
            viewModel.actionWatcher.observe { action ->
                mapper.mapActionOrNull(action)?.let { shown ->
                    onAction(json.encodeToJsonElement(BooksAction.serializer(), shown))
                }
            }
        },
        handleEvent = { event ->
            mapper
                .mapEventOrNull(
                    event = json.decodeFromJsonElement(BooksEvent.serializer(), event),
                    state = viewModel.uiState.value,
                )?.let(viewModel::onEvent)
        },
        clear = holder::clear,
    )
}
