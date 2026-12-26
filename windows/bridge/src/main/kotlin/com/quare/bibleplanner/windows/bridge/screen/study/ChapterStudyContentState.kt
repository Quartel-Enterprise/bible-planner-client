package com.quare.bibleplanner.windows.bridge.screen.study

import kotlinx.serialization.Serializable

@Serializable
internal data class ChapterStudyContentState(
    val summary: String,
    val context: String,
    val outline: List<OutlineSectionState>,
    val peopleAndPlaces: List<String>,
    val keyVerse: KeyVerseState?,
    val references: List<StudyReferenceState>,
    val questions: List<String>,
)
