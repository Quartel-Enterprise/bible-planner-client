package com.quare.bibleplanner.core.episodes.domain.usecase

import com.quare.bibleplanner.core.episodes.domain.model.EpisodeDownloadKeyModel

fun interface DeleteEpisodeDownload {
    suspend operator fun invoke(key: EpisodeDownloadKeyModel)
}
