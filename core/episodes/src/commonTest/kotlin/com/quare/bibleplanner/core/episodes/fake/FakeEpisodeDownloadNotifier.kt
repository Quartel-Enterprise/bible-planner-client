package com.quare.bibleplanner.core.episodes.fake

import com.quare.bibleplanner.core.episodes.domain.coordinator.EpisodeDownloadNotifier
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeDownloadKeyModel

internal class FakeEpisodeDownloadNotifier : EpisodeDownloadNotifier {
    // What was shown, in order, such as "started GEN 3" or "progress GEN 3 0.4".
    val shown = mutableListOf<String>()
    val kept = mutableListOf<Set<EpisodeDownloadKeyModel>>()

    override suspend fun showStarted(key: EpisodeDownloadKeyModel) {
        shown += "started ${key.toText()}"
    }

    override fun showProgress(
        key: EpisodeDownloadKeyModel,
        progress: Float,
    ) {
        shown += "progress ${key.toText()} $progress"
    }

    override suspend fun showPaused(key: EpisodeDownloadKeyModel) {
        shown += "paused ${key.toText()}"
    }

    override suspend fun showComplete(key: EpisodeDownloadKeyModel) {
        shown += "complete ${key.toText()}"
    }

    override suspend fun showFailed(key: EpisodeDownloadKeyModel) {
        shown += "failed ${key.toText()}"
    }

    override suspend fun dismiss(key: EpisodeDownloadKeyModel) {
        shown += "dismissed ${key.toText()}"
    }

    override suspend fun keepOnly(keys: Set<EpisodeDownloadKeyModel>) {
        kept += keys
    }

    private fun EpisodeDownloadKeyModel.toText(): String = "${bookId.name} $episode"
}
