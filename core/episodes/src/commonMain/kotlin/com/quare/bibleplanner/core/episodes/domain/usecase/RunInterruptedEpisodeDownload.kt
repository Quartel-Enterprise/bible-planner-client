package com.quare.bibleplanner.core.episodes.domain.usecase

import com.quare.bibleplanner.core.episodes.domain.model.EpisodeDownloadKeyModel

// Why: resumes the episode's stopped download, if any, and returns once none of it is under way.
fun interface RunInterruptedEpisodeDownload {
    suspend operator fun invoke(key: EpisodeDownloadKeyModel)
}
