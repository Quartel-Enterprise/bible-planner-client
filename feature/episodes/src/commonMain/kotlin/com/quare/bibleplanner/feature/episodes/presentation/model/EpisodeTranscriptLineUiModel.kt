package com.quare.bibleplanner.feature.episodes.presentation.model

import kotlin.time.Duration

data class EpisodeTranscriptLineUiModel(
    val number: Int,
    val speakerId: String,
    val speakerName: String,
    val start: Duration,
    val text: String,
)
