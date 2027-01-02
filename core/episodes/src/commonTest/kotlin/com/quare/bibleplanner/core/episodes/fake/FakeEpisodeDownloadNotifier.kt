package com.quare.bibleplanner.core.episodes.fake

import com.quare.bibleplanner.core.episodes.domain.coordinator.EpisodeDownloadNotifier
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeDownloadKeyModel

// Records in shown, in order, such as "started GEN 3" or "progress GEN 3 0.4"; a test may share it with another fake.
internal class FakeEpisodeDownloadNotifier(
    val shown: MutableList<String> = mutableListOf(),
) : EpisodeDownloadNotifier {
    val kept = mutableListOf<Set<EpisodeDownloadKeyModel>>()

    // As the interface promises, only showStarted shows a dismissed download again.
    private val started = mutableSetOf<EpisodeDownloadKeyModel>()

    // Runs before the end of a download, or its dismissal, counts as shown, so a test can hold it back.
    var beforeEndShown: suspend () -> Unit = {}

    override suspend fun showStarted(key: EpisodeDownloadKeyModel) {
        started += key
        shown += "started ${key.toText()}"
    }

    override fun showProgress(
        key: EpisodeDownloadKeyModel,
        progress: Float,
    ) {
        if (key in started) shown += "progress ${key.toText()} $progress"
    }

    override suspend fun showPaused(key: EpisodeDownloadKeyModel) {
        beforeEndShown()
        if (key in started) shown += "paused ${key.toText()}"
    }

    override suspend fun showComplete(key: EpisodeDownloadKeyModel) {
        beforeEndShown()
        shown += "complete ${key.toText()}"
    }

    override suspend fun showFailed(key: EpisodeDownloadKeyModel) {
        beforeEndShown()
        shown += "failed ${key.toText()}"
    }

    override suspend fun dismiss(key: EpisodeDownloadKeyModel) {
        beforeEndShown()
        started -= key
        shown += "dismissed ${key.toText()}"
    }

    override suspend fun dismissAll() {
        shown += "dismissAll"
    }

    override suspend fun keepOnly(keys: Set<EpisodeDownloadKeyModel>) {
        kept += keys
        shown += "keepOnly"
    }

    private fun EpisodeDownloadKeyModel.toText(): String = "${bookId.name} $episode"
}
