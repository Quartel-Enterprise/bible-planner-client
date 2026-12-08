package com.quare.bibleplanner.core.episodes.domain.model

import com.quare.bibleplanner.core.utils.locale.Language

data class EpisodeProgressModel(
    val episode: Int,
    val language: Language,
    val positionSeconds: Double,
    val isFinished: Boolean,
    val updatedAtEpochMillis: Long,
)
