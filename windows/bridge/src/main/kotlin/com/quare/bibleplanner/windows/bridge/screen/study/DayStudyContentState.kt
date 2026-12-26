package com.quare.bibleplanner.windows.bridge.screen.study

import kotlinx.serialization.Serializable

@Serializable
internal data class DayStudyContentState(
    val overview: String,
    val chapters: List<StudyEntryState>,
    val takeaways: List<String>,
    val context: String,
    val facts: List<StudyEntryState>,
    val questions: List<StudyEntryState>,
)
