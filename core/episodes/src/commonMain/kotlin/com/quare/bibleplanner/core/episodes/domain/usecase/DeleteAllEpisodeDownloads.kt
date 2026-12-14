package com.quare.bibleplanner.core.episodes.domain.usecase

import com.quare.bibleplanner.core.episodes.domain.model.EpisodeDownloadKeyModel

// Why: answers the downloads it cancelled on the way, which the person removed too.
fun interface DeleteAllEpisodeDownloads {
    suspend operator fun invoke(): List<EpisodeDownloadKeyModel>
}
