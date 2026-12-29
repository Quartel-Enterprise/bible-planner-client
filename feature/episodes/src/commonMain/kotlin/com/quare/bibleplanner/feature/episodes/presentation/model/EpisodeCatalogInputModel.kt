package com.quare.bibleplanner.feature.episodes.presentation.model

import com.quare.bibleplanner.core.episodes.domain.model.EpisodeCatalogModel
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeSuggestionModel

internal data class EpisodeCatalogInputModel(
    val catalog: EpisodeCatalogModel,
    val isPro: Boolean,
    val suggestion: EpisodeSuggestionModel?,
)
