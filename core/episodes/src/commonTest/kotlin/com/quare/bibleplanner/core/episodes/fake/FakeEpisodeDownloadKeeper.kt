package com.quare.bibleplanner.core.episodes.fake

import com.quare.bibleplanner.core.episodes.domain.coordinator.EpisodeDownloadKeeper
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeDownloadKeyModel
import kotlinx.coroutines.Job

// Never ends the background time by itself: a test does it with expire.
internal class FakeEpisodeDownloadKeeper : EpisodeDownloadKeeper {
    val kept = mutableListOf<Pair<EpisodeDownloadKeyModel, Job>>()
    val forgotten = mutableListOf<EpisodeDownloadKeyModel>()
    private val expirations = mutableListOf<suspend () -> Unit>()

    override fun keep(
        key: EpisodeDownloadKeyModel,
        download: Job,
        onExpired: suspend () -> Unit,
    ) {
        kept += key to download
        expirations += onExpired
    }

    override fun forget(key: EpisodeDownloadKeyModel) {
        forgotten += key
    }

    suspend fun expire(key: EpisodeDownloadKeyModel) {
        expireAt(kept.indexOfLast { (keptKey, _) -> keptKey == key })
    }

    suspend fun expireAt(index: Int) {
        expirations[index]()
    }
}
