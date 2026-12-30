package com.quare.bibleplanner.core.watch.presentation.nowplaying

import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsEventNames
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsParams
import com.quare.bibleplanner.core.provider.analytics.domain.usecase.TrackEvent
import com.quare.bibleplanner.core.watch.domain.model.WatchNowPlayingModel
import com.quare.bibleplanner.core.watch.domain.usecase.ObserveWatchNowPlaying
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch

// Why: leaving a player doesn't stop it, and this is the way back to it from anywhere in the app.
class WatchNowPlayingPresenter internal constructor(
    private val coroutineScope: CoroutineScope,
    private val observeWatchNowPlaying: ObserveWatchNowPlaying,
    private val trackEvent: TrackEvent,
) {
    val uiState: StateFlow<WatchNowPlayingModel?>
        field = MutableStateFlow<WatchNowPlayingModel?>(null)

    // Why: the system may ask for the player before the app is on screen.
    private val actionChannel = Channel<WatchNowPlayingUiAction>(Channel.BUFFERED)
    val uiAction: Flow<WatchNowPlayingUiAction> = actionChannel.receiveAsFlow()

    init {
        coroutineScope.launch {
            observeWatchNowPlaying().collect { nowPlaying -> uiState.value = nowPlaying }
        }
    }

    fun onEvent(event: WatchNowPlayingUiEvent) {
        when (event) {
            WatchNowPlayingUiEvent.OnClick -> uiState.value?.let(::openFromApp)
            WatchNowPlayingUiEvent.OnSystemRequest -> openFromSystem()
        }
    }

    private fun openFromApp(nowPlaying: WatchNowPlayingModel) {
        trackClick(nowPlaying)
        coroutineScope.launch { open(nowPlaying) }
    }

    // Why: it may be what opened the app, when nothing was collected into the state yet.
    private fun openFromSystem() {
        coroutineScope.launch { observeWatchNowPlaying().first()?.let { nowPlaying -> open(nowPlaying) } }
    }

    private suspend fun open(nowPlaying: WatchNowPlayingModel) {
        actionChannel.send(WatchNowPlayingUiAction.OpenPlayer(nowPlaying))
    }

    private fun trackClick(nowPlaying: WatchNowPlayingModel) {
        when (nowPlaying) {
            is WatchNowPlayingModel.Listening -> trackEvent(
                name = AnalyticsEventNames.CHAPTER_LISTENING_PLAYER_OPENED,
                params = mapOf(AnalyticsParams.SOURCE to SOURCE_VALUE),
            )

            is WatchNowPlayingModel.Episode -> trackEvent(
                name = AnalyticsEventNames.EPISODE_MINI_PLAYER_CLICKED,
                params = mapOf(
                    AnalyticsParams.BOOK_ID to nowPlaying.bookId.name.lowercase(),
                    AnalyticsParams.EPISODE_NUMBER to nowPlaying.episodeNumber,
                    AnalyticsParams.TARGET to PLAYER_TARGET,
                ),
            )
        }
    }

    private companion object {
        const val SOURCE_VALUE = "watch_home"
        const val PLAYER_TARGET = "player"
    }
}
