package com.quare.bibleplanner.core.episodes.domain.model

data class EpisodeTimelineModel(
    val title: String,
    val speakers: Map<String, String>,
    val lines: List<TimelineLineModel>,
    val cues: List<TimelineCueModel>,
    val scenes: List<TimelineSceneModel>,
    val elements: List<TimelineElementModel>,
    // Why: empty when the file names no parts, so the platforms hide "In this episode".
    val parts: List<TimelinePartModel>,
)
