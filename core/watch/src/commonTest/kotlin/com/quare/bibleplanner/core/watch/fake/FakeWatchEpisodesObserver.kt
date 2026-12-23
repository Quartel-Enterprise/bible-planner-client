package com.quare.bibleplanner.core.watch.fake

import com.quare.bibleplanner.core.watch.domain.model.WatchEpisodesModel
import com.quare.bibleplanner.core.watch.domain.usecase.ObserveWatchEpisodes
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flow

/**
 * Each collection counts as one more time the server was asked for the catalog. Null until it answers.
 */
internal class FakeWatchEpisodesObserver(
    episodes: WatchEpisodesModel?,
) : ObserveWatchEpisodes {
    val episodes = MutableStateFlow(episodes)
    var collectionCount = 0
        private set

    override fun invoke(): Flow<WatchEpisodesModel> = flow {
        collectionCount++
        emitAll(episodes.filterNotNull())
    }
}
