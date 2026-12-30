package com.quare.bibleplanner.watch

import com.quare.bibleplanner.core.watch.domain.model.WatchNowPlayingModel

// Why: a holder's state can't be null, and null is what says that nothing is playing.
data class WatchNowPlayingState(
    val nowPlaying: WatchNowPlayingModel?,
)
