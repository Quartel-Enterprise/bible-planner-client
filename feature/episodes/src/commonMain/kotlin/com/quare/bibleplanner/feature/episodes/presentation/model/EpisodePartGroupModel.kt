package com.quare.bibleplanner.feature.episodes.presentation.model

import com.quare.bibleplanner.core.episodes.domain.model.EpisodeModel

internal data class EpisodePartGroupModel(
    val title: EpisodePartTitleModel,
    val episodes: List<EpisodeModel>,
)
