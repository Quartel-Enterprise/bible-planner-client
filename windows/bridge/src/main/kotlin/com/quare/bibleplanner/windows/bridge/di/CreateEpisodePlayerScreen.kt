package com.quare.bibleplanner.windows.bridge.di

import androidx.lifecycle.viewModelScope
import com.quare.bibleplanner.core.model.route.EpisodePlayerNavRoute
import com.quare.bibleplanner.core.presentation.bridge.FlowWatcher
import com.quare.bibleplanner.core.presentation.bridge.ViewModelHolder
import com.quare.bibleplanner.feature.episodes.presentation.viewmodel.EpisodePlayerViewModel
import com.quare.bibleplanner.windows.bridge.screen.BridgeScreen
import com.quare.bibleplanner.windows.bridge.screen.ViewModelBridgeScreen
import com.quare.bibleplanner.windows.bridge.screen.episodes.EpisodePlayerAction
import com.quare.bibleplanner.windows.bridge.screen.episodes.EpisodePlayerEvent
import com.quare.bibleplanner.windows.bridge.screen.episodes.EpisodePlayerMapper
import com.quare.bibleplanner.windows.bridge.screen.episodes.EpisodePlayerState
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.mapNotNull
import kotlinx.serialization.json.Json
import org.koin.core.Koin
import org.koin.core.parameter.parametersOf

private val mapper = EpisodePlayerMapper()

internal fun createEpisodePlayerScreen(
    koin: Koin,
    json: Json,
    route: EpisodePlayerNavRoute,
): BridgeScreen {
    val holder = ViewModelHolder(EpisodePlayerViewModel::class) { koin.get { parametersOf(route) } }
    val viewModel = holder.viewModel
    val frames = FlowWatcher(
        flow = viewModel.uiState.mapNotNull(mapper::mapFrameOrNull).distinctUntilChanged(),
        scope = viewModel.viewModelScope,
    )
    return ViewModelBridgeScreen(
        stateWatcher = FlowWatcher(
            flow = viewModel.uiState.map(mapper::mapState).distinctUntilChanged(),
            scope = viewModel.viewModelScope,
        ),
        encodeState = { state -> json.encodeToJsonElement(EpisodePlayerState.serializer(), state) },
        watchActions = { onAction ->
            fun tell(action: EpisodePlayerAction) {
                onAction(json.encodeToJsonElement(EpisodePlayerAction.serializer(), action))
            }

            frames.observe { frame -> tell(EpisodePlayerAction.Frame(frame)) }
            viewModel.actionWatcher.observe { action -> tell(EpisodePlayerAction.Notice(mapper.mapAction(action))) }
        },
        handleEvent = { event ->
            mapper
                .mapEventOrNull(
                    event = json.decodeFromJsonElement(EpisodePlayerEvent.serializer(), event),
                    state = viewModel.uiState.value,
                )?.let(viewModel::onEvent)
        },
        clear = holder::clear,
    )
}
