package com.quare.bibleplanner.core.episodes.domain.model

data class TimelineGridHighlightModel(
    val column: Int,
    val fromSeconds: Double,
    val toSeconds: Double,
)
