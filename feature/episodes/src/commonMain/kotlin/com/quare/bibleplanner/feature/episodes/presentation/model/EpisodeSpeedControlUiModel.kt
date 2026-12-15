package com.quare.bibleplanner.feature.episodes.presentation.model

// Why: − and + send the neighbour step these hold, null at either end of the range, so every platform steps alike.
data class EpisodeSpeedControlUiModel(
    val presets: List<Float>,
    val min: Float,
    val max: Float,
    val step: Float,
    val slower: Float?,
    val faster: Float?,
)
