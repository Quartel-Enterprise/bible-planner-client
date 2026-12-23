package com.quare.bibleplanner.core.watch.domain.usecase

import com.quare.bibleplanner.core.watch.domain.model.WatchEpisodesModel
import kotlinx.coroutines.flow.Flow

// Why: each collection asks the server for the published series, so collecting again is how a screen tries again.
fun interface ObserveWatchEpisodes {
    operator fun invoke(): Flow<WatchEpisodesModel>
}
