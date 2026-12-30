package com.quare.bibleplanner.core.watch.domain.usecase

import com.quare.bibleplanner.core.watch.domain.model.WatchNowPlayingModel
import kotlinx.coroutines.flow.Flow

// Why: null when there is no player to go back to.
fun interface ObserveWatchNowPlaying {
    operator fun invoke(): Flow<WatchNowPlayingModel?>
}
