package com.quare.bibleplanner.windows.bridge.di

import androidx.lifecycle.viewModelScope
import com.quare.bibleplanner.core.model.route.BookDetailsNavRoute
import com.quare.bibleplanner.core.model.route.EpisodeSeriesNavRoute
import com.quare.bibleplanner.core.presentation.bridge.FlowWatcher
import com.quare.bibleplanner.core.presentation.bridge.ViewModelHolder
import com.quare.bibleplanner.core.prostatus.domain.usecase.ObserveIsProUser
import com.quare.bibleplanner.feature.episodes.presentation.viewmodel.BookEpisodesSectionViewModel
import com.quare.bibleplanner.feature.episodes.presentation.viewmodel.EpisodeMiniPlayerViewModel
import com.quare.bibleplanner.feature.episodes.presentation.viewmodel.EpisodeSeriesViewModel
import com.quare.bibleplanner.feature.episodes.presentation.viewmodel.EpisodesViewModel
import com.quare.bibleplanner.windows.bridge.screen.BridgeScreen
import com.quare.bibleplanner.windows.bridge.screen.ViewModelBridgeScreen
import com.quare.bibleplanner.windows.bridge.screen.episodes.BookSeriesEvent
import com.quare.bibleplanner.windows.bridge.screen.episodes.BookSeriesState
import com.quare.bibleplanner.windows.bridge.screen.episodes.EpisodeBarEvent
import com.quare.bibleplanner.windows.bridge.screen.episodes.EpisodeBarState
import com.quare.bibleplanner.windows.bridge.screen.episodes.EpisodeNotice
import com.quare.bibleplanner.windows.bridge.screen.episodes.EpisodesEvent
import com.quare.bibleplanner.windows.bridge.screen.episodes.EpisodesMapper
import com.quare.bibleplanner.windows.bridge.screen.episodes.EpisodesState
import com.quare.bibleplanner.windows.bridge.screen.episodes.ObserveProEpisode
import com.quare.bibleplanner.windows.bridge.screen.episodes.ProEpisodeState
import com.quare.bibleplanner.windows.bridge.screen.episodes.SeriesEvent
import com.quare.bibleplanner.windows.bridge.screen.episodes.SeriesState
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.serialization.json.Json
import org.koin.core.Koin
import org.koin.core.parameter.parametersOf

private val mapper = EpisodesMapper()

internal fun createEpisodesScreen(
    koin: Koin,
    json: Json,
): BridgeScreen {
    val holder = ViewModelHolder(EpisodesViewModel::class) { koin.get() }
    val viewModel = holder.viewModel
    return ViewModelBridgeScreen(
        stateWatcher = viewModel.stateWatcher,
        encodeState = { state -> json.encodeToJsonElement(EpisodesState.serializer(), mapper.mapState(state)) },
        watchActions = { onAction ->
            viewModel.actionWatcher.observe { action ->
                mapper.mapActionOrNull(action)?.let { notice ->
                    onAction(json.encodeToJsonElement(EpisodeNotice.serializer(), notice))
                }
            }
        },
        handleEvent = { event ->
            mapper
                .mapEventOrNull(
                    event = json.decodeFromJsonElement(EpisodesEvent.serializer(), event),
                    state = viewModel.uiState.value,
                )?.let(viewModel::onEvent)
        },
        clear = holder::clear,
    )
}

internal fun createSeriesScreen(
    koin: Koin,
    json: Json,
    route: EpisodeSeriesNavRoute,
): BridgeScreen {
    val holder = ViewModelHolder(EpisodeSeriesViewModel::class) { koin.get { parametersOf(route) } }
    val viewModel = holder.viewModel
    return ViewModelBridgeScreen(
        stateWatcher = viewModel.stateWatcher,
        encodeState = { state -> json.encodeToJsonElement(SeriesState.serializer(), mapper.mapSeries(state)) },
        watchActions = { onAction ->
            viewModel.actionWatcher.observe { action ->
                onAction(json.encodeToJsonElement(EpisodeNotice.serializer(), mapper.mapSeriesAction(action)))
            }
        },
        handleEvent = { event ->
            mapper
                .mapSeriesEventOrNull(json.decodeFromJsonElement(SeriesEvent.serializer(), event))
                ?.let(viewModel::onEvent)
        },
        clear = holder::clear,
    )
}

internal fun createBookSeriesScreen(
    koin: Koin,
    json: Json,
    route: BookDetailsNavRoute,
): BridgeScreen {
    val holder = ViewModelHolder(BookEpisodesSectionViewModel::class) { koin.get { parametersOf(route) } }
    val viewModel = holder.viewModel
    return ViewModelBridgeScreen(
        stateWatcher = viewModel.stateWatcher,
        encodeState = { state -> json.encodeToJsonElement(BookSeriesState.serializer(), mapper.mapBookSeries(state)) },
        watchActions = { onAction ->
            viewModel.actionWatcher.observe { action ->
                onAction(json.encodeToJsonElement(EpisodeNotice.serializer(), mapper.mapBookSeriesAction(action)))
            }
        },
        handleEvent = { event ->
            viewModel.onEvent(
                mapper.mapBookSeriesEvent(json.decodeFromJsonElement(BookSeriesEvent.serializer(), event)),
            )
        },
        clear = holder::clear,
    )
}

// Why: open while the app is, for the bar under every page.
internal fun createEpisodeBarScreen(
    koin: Koin,
    json: Json,
): BridgeScreen {
    val holder = ViewModelHolder(EpisodeMiniPlayerViewModel::class) { koin.get() }
    val viewModel = holder.viewModel
    return ViewModelBridgeScreen(
        stateWatcher = FlowWatcher(
            flow = viewModel.uiState.map(mapper::mapBar).distinctUntilChanged(),
            scope = viewModel.viewModelScope,
        ),
        encodeState = { state -> json.encodeToJsonElement(EpisodeBarState.serializer(), state) },
        watchActions = {},
        handleEvent = { event ->
            viewModel.onEvent(mapper.mapBarEvent(json.decodeFromJsonElement(EpisodeBarEvent.serializer(), event)))
        },
        clear = holder::clear,
    )
}

// Why: in place of the paywall until it is here. The app closes it by its entry of the back stack.
internal fun createProEpisodeScreen(
    koin: Koin,
    json: Json,
): BridgeScreen {
    val scope = MainScope()
    return ViewModelBridgeScreen(
        stateWatcher = FlowWatcher(
            flow = ObserveProEpisode(koin.get<ObserveIsProUser>())(),
            scope = scope,
        ),
        encodeState = { state -> json.encodeToJsonElement(ProEpisodeState.serializer(), state) },
        watchActions = {},
        handleEvent = { error("This dialog has no events") },
        clear = scope::cancel,
    )
}
