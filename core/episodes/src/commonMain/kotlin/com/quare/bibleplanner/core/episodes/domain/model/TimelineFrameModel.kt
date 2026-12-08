package com.quare.bibleplanner.core.episodes.domain.model

// Why: everything the stage draws at one instant, so each platform's UI only follows this state.
data class TimelineFrameModel(
    val scenes: List<ActiveSceneModel>,
    val elements: List<ActiveElementModel>,
    val cue: TimelineCueModel?,
    val speakerId: String?,
    val lineNumber: Int?,
)
