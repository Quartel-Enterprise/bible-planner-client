package com.quare.bibleplanner.core.episodes.domain.usecase

import com.quare.bibleplanner.core.episodes.domain.model.EpisodeDownloadKeyModel

fun interface CancelEpisodeDownload {
    operator fun invoke(key: EpisodeDownloadKeyModel)
}
