package com.quare.bibleplanner.core.watch.presentation.episodes

import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsEventNames
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsParams
import com.quare.bibleplanner.core.provider.analytics.domain.usecase.TrackEvent
import com.quare.bibleplanner.core.watch.domain.usecase.ObserveWatchEpisodes
import com.quare.bibleplanner.core.watch.presentation.trackAutomatically
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

class WatchEpisodesPresenter internal constructor(
    private val coroutineScope: CoroutineScope,
    private val observeWatchEpisodes: ObserveWatchEpisodes,
    private val watchEpisodesUiStateMapper: WatchEpisodesUiStateMapper,
    private val trackEvent: TrackEvent,
) {
    val uiState: StateFlow<WatchEpisodesUiState>
        field = MutableStateFlow<WatchEpisodesUiState>(WatchEpisodesUiState.Loading)

    val uiAction: SharedFlow<WatchEpisodesUiAction>
        field = MutableSharedFlow<WatchEpisodesUiAction>(extraBufferCapacity = 1)

    private var loadJob: Job? = null

    init {
        load()
    }

    fun onEvent(event: WatchEpisodesUiEvent) {
        event.analytics.trackAutomatically(trackEvent)
        when (event) {
            WatchEpisodesUiEvent.OnListenClick -> openPlayer()
            WatchEpisodesUiEvent.OnAllEpisodesClick -> emit(WatchEpisodesUiAction.OpenEpisodeList)
            WatchEpisodesUiEvent.OnRetryClick -> load()
        }
    }

    private fun load() {
        loadJob?.cancel()
        loadJob = coroutineScope.launch {
            observeWatchEpisodes().collect { episodes -> uiState.value = watchEpisodesUiStateMapper.map(episodes) }
        }
    }

    private fun openPlayer() {
        val state = uiState.value as? WatchEpisodesUiState.Loaded ?: return
        trackEvent(
            name = AnalyticsEventNames.EPISODE_SERIES_CONTINUE_CLICKED,
            params = mapOf(
                AnalyticsParams.BOOK_ID to state.bookId.name.lowercase(),
                AnalyticsParams.EPISODE_NUMBER to state.episodeNumber,
                AnalyticsParams.SOURCE to EPISODES_SOURCE,
            ),
        )
        emit(
            WatchEpisodesUiAction.OpenPlayer(
                bookId = state.bookId,
                episodeNumber = state.episodeNumber,
            ),
        )
    }

    private fun emit(action: WatchEpisodesUiAction) {
        coroutineScope.launch { uiAction.emit(action) }
    }
}
