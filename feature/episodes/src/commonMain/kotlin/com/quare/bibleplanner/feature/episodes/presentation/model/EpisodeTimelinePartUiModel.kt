package com.quare.bibleplanner.feature.episodes.presentation.model

import kotlin.time.Duration

// Why: a row of "In this episode"; lineNumber is what a tap seeks to, as a transcript line's number is.
data class EpisodeTimelinePartUiModel(
    val lineNumber: Int,
    val title: String,
    val start: Duration,
)
