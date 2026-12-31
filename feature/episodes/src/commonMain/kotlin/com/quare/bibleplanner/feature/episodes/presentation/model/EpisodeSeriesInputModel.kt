package com.quare.bibleplanner.feature.episodes.presentation.model

import com.quare.bibleplanner.core.chapterlistening.domain.model.EpisodePlaybackSessionModel
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeDownloadsModel
import com.quare.bibleplanner.feature.episodes.domain.model.BookSeriesModel

internal data class EpisodeSeriesInputModel(
    val bookSeries: BookSeriesModel,
    val locale: EpisodeLocaleModel,
    val isPro: Boolean,
    val session: EpisodePlaybackSessionModel?,
    val downloads: EpisodeDownloadsModel,
    val celebratedEpisodeCount: Int?,
    val isPlayerShown: Boolean,
    val areCoverAnimationsEnabled: Boolean,
)
