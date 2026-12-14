package com.quare.bibleplanner.core.episodes.domain.usecase

import com.quare.bibleplanner.core.episodes.domain.model.EpisodeDownloadKeyModel

fun interface StartEpisodeDownload {
    operator fun invoke(key: EpisodeDownloadKeyModel): Boolean
}
