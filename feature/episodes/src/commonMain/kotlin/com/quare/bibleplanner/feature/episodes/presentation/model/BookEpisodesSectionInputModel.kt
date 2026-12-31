package com.quare.bibleplanner.feature.episodes.presentation.model

import com.quare.bibleplanner.feature.episodes.domain.model.BookSeriesModel

internal data class BookEpisodesSectionInputModel(
    val bookSeries: BookSeriesModel,
    val locale: EpisodeLocaleModel,
    val areCoverAnimationsEnabled: Boolean,
)
