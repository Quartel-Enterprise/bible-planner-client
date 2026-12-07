package com.quare.bibleplanner.core.episodes.domain.model

data class TimelineCueModel(
    val startSeconds: Double,
    val endSeconds: Double,
    val text: String,
    val speakerId: String?,
)
