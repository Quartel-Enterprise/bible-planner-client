package com.quare.bibleplanner.feature.episodes.presentation.model

import com.quare.bibleplanner.core.episodes.domain.model.ContinueEpisodeKind

data class SeriesContinueUiModel(
    val episodeNumber: Int,
    val kind: ContinueEpisodeKind,
)
