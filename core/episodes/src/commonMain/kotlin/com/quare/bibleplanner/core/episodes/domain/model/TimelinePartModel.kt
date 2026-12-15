package com.quare.bibleplanner.core.episodes.domain.model

// Why: a named stretch of the episode, from the start of lineNumber until the next part starts.
data class TimelinePartModel(
    val title: String,
    val lineNumber: Int,
    val startSeconds: Double,
)
