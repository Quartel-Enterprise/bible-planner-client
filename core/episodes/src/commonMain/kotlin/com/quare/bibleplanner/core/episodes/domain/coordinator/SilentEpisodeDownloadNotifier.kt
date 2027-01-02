package com.quare.bibleplanner.core.episodes.domain.coordinator

import com.quare.bibleplanner.core.episodes.domain.model.EpisodeDownloadKeyModel

// Why: nothing to show outside the app from here; on Android the worker that keeps the download shows its notification.
internal class SilentEpisodeDownloadNotifier : EpisodeDownloadNotifier {
    override suspend fun showStarted(key: EpisodeDownloadKeyModel) {
        // Why: nothing to show.
    }

    override fun showProgress(
        key: EpisodeDownloadKeyModel,
        progress: Float,
    ) {
        // Why: nothing to show.
    }

    override suspend fun showPaused(key: EpisodeDownloadKeyModel) {
        // Why: nothing to show.
    }

    override suspend fun showComplete(key: EpisodeDownloadKeyModel) {
        // Why: nothing to show.
    }

    override suspend fun showFailed(key: EpisodeDownloadKeyModel) {
        // Why: nothing to show.
    }

    override suspend fun dismiss(key: EpisodeDownloadKeyModel) {
        // Why: nothing to show.
    }

    override suspend fun dismissAll() {
        // Why: nothing to show.
    }

    override suspend fun keepOnly(keys: Set<EpisodeDownloadKeyModel>) {
        // Why: nothing to show.
    }
}
