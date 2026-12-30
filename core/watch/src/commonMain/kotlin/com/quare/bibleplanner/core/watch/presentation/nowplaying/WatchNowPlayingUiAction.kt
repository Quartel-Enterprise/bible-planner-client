package com.quare.bibleplanner.core.watch.presentation.nowplaying

import com.quare.bibleplanner.core.watch.domain.model.WatchNowPlayingModel

sealed interface WatchNowPlayingUiAction {
    data class OpenPlayer(
        val nowPlaying: WatchNowPlayingModel,
    ) : WatchNowPlayingUiAction
}
