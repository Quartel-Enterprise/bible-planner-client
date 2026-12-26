package com.quare.bibleplanner.windows.bridge.di

import androidx.lifecycle.viewModelScope
import com.quare.bibleplanner.core.model.route.BookDetailsNavRoute
import com.quare.bibleplanner.core.presentation.bridge.FlowWatcher
import com.quare.bibleplanner.core.presentation.bridge.ViewModelHolder
import com.quare.bibleplanner.core.provider.language.domain.usecase.GetAppLanguageFlow
import com.quare.bibleplanner.feature.bookdetails.presentation.utils.readSynopsis
import com.quare.bibleplanner.feature.bookdetails.presentation.viewmodel.BookDetailsViewModel
import com.quare.bibleplanner.windows.bridge.screen.BridgeScreen
import com.quare.bibleplanner.windows.bridge.screen.ViewModelBridgeScreen
import com.quare.bibleplanner.windows.bridge.screen.bookdetails.BookDetailsEvent
import com.quare.bibleplanner.windows.bridge.screen.bookdetails.BookDetailsMapper
import com.quare.bibleplanner.windows.bridge.screen.bookdetails.BookDetailsState
import kotlinx.coroutines.flow.combine
import kotlinx.serialization.json.Json
import org.koin.core.Koin
import org.koin.core.parameter.parametersOf

internal fun createBookDetailsScreen(
    koin: Koin,
    json: Json,
    route: BookDetailsNavRoute,
): BridgeScreen {
    val holder = ViewModelHolder(BookDetailsViewModel::class) { koin.get { parametersOf(route) } }
    val viewModel = holder.viewModel
    val mapper = BookDetailsMapper { bookId, language -> bookId.readSynopsis(language) }
    return ViewModelBridgeScreen(
        stateWatcher = FlowWatcher(
            flow = combine(
                viewModel.uiState,
                koin.get<GetAppLanguageFlow>()(),
                mapper::mapState,
            ),
            scope = viewModel.viewModelScope,
        ),
        encodeState = { state -> json.encodeToJsonElement(BookDetailsState.serializer(), state) },
        watchActions = {},
        handleEvent = { event ->
            viewModel.onEvent(mapper.mapEvent(json.decodeFromJsonElement(BookDetailsEvent.serializer(), event)))
        },
        clear = holder::clear,
    )
}
