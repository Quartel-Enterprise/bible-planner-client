package com.quare.bibleplanner.feature.episodes.presentation.helper

import com.quare.bibleplanner.core.episodes.domain.model.EpisodeModel
import com.quare.bibleplanner.core.episodes.domain.model.isFree

internal fun EpisodeModel.isLocked(isPro: Boolean): Boolean = !isFree && !isPro
