package com.quare.bibleplanner.core.episodes.data.mapper

import com.quare.bibleplanner.core.episodes.domain.model.EpisodeSeriesModel
import com.quare.bibleplanner.core.utils.locale.Language

// Why: the system player and a download show the picture the lists do, which may not be the one the timeline names.
internal fun EpisodeSeriesModel.findThumbnailUrlOrNull(
    episode: Int,
    language: Language,
): String? = episodes
    .find { listed -> listed.number == episode }
    ?.languages
    ?.get(language)
    ?.thumbnailUrl
