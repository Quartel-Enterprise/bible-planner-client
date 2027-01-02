package com.quare.bibleplanner.core.episodes.domain.coordinator

import com.quare.bibleplanner.core.episodes.domain.model.EpisodeDownloadKeyModel
import kotlinx.coroutines.Job

// Why: an app that isn't suspended in the background (macOS, the JVM) keeps its downloads running on its own.
internal class InProcessEpisodeDownloadKeeper : EpisodeDownloadKeeper {
    override fun keep(
        key: EpisodeDownloadKeyModel,
        download: Job,
        onExpired: suspend () -> Unit,
    ) {
        // Why: nothing suspends the app, so the download needs no extra time.
    }

    override fun forget(key: EpisodeDownloadKeyModel) {
        // Why: nothing was kept for the download.
    }
}
