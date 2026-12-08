package com.quare.bibleplanner.feature.episodes.presentation.mapper

import com.quare.bibleplanner.feature.episodes.presentation.model.ContinueEpisodeModel
import com.quare.bibleplanner.feature.episodes.presentation.model.SeriesContinueUiModel

internal fun ContinueEpisodeModel.toSeriesContinueUiModel(): SeriesContinueUiModel = SeriesContinueUiModel(
    episodeNumber = episode.number,
    kind = kind,
)
