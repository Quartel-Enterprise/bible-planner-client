package com.quare.bibleplanner.core.episodes.domain.usecase

import com.quare.bibleplanner.core.episodes.domain.model.EpisodeDownloadKeyModel

// Why: resumes the episode's stopped download, if any, then tells whether it's still stopped once it isn't running.
fun interface RunInterruptedEpisodeDownload {
    suspend operator fun invoke(key: EpisodeDownloadKeyModel): Boolean
}
