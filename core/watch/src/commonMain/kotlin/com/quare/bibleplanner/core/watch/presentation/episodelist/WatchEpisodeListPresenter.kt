package com.quare.bibleplanner.core.watch.presentation.episodelist

import com.quare.bibleplanner.core.chapterlistening.domain.episode.EpisodePlaybackController
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.provider.analytics.domain.usecase.TrackEvent
import com.quare.bibleplanner.core.watch.domain.usecase.ObserveWatchEpisodes
import com.quare.bibleplanner.core.watch.presentation.trackAutomatically
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

class WatchEpisodeListPresenter internal constructor(
    private val coroutineScope: CoroutineScope,
    private val observeWatchEpisodes: ObserveWatchEpisodes,
    private val controller: EpisodePlaybackController,
    private val watchEpisodeListUiStateMapper: WatchEpisodeListUiStateMapper,
    private val trackEvent: TrackEvent,
) {
    val uiState: StateFlow<WatchEpisodeListUiState>
        field = MutableStateFlow<WatchEpisodeListUiState>(WatchEpisodeListUiState.Loading)

    val uiAction: SharedFlow<WatchEpisodeListUiAction>
        field = MutableSharedFlow<WatchEpisodeListUiAction>(extraBufferCapacity = 1)

    private var loadJob: Job? = null

    init {
        load()
    }

    fun onEvent(event: WatchEpisodeListUiEvent) {
        event.analytics.trackAutomatically(trackEvent)
        when (event) {
            is WatchEpisodeListUiEvent.OnEpisodeClick -> openPlayer(event)
            WatchEpisodeListUiEvent.OnRetryClick -> load()
        }
    }

    private fun load() {
        loadJob?.cancel()
        loadJob = coroutineScope.launch {
            combine(
                observeWatchEpisodes(),
                observePlayingEpisode(),
            ) { episodes, playingEpisode ->
                watchEpisodeListUiStateMapper.map(
                    episodes = episodes,
                    playingEpisode = playingEpisode,
                )
            }.collect { state -> uiState.value = state }
        }
    }

    // Why: the player's state changes several times a second, and the rows only follow which episode plays.
    private fun observePlayingEpisode(): Flow<Pair<BookId, Int>?> = controller.state
        .map { state -> state.session?.takeIf { it.isPlaying }?.let { session -> session.bookId to session.episode } }
        .distinctUntilChanged()

    private fun openPlayer(event: WatchEpisodeListUiEvent.OnEpisodeClick) {
        coroutineScope.launch {
            uiAction.emit(
                WatchEpisodeListUiAction.OpenPlayer(
                    bookId = event.bookId,
                    episodeNumber = event.row.number,
                ),
            )
        }
    }
}
