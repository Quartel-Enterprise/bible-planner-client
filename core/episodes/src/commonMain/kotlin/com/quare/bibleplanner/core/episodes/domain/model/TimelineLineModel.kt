package com.quare.bibleplanner.core.episodes.domain.model

data class TimelineLineModel(
    val number: Int,
    val speakerId: String,
    val startSeconds: Double,
    val endSeconds: Double,
    val text: String,
)
