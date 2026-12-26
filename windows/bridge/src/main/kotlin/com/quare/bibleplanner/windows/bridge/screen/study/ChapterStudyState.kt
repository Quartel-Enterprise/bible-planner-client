package com.quare.bibleplanner.windows.bridge.screen.study

import kotlinx.serialization.Serializable

// Why: at most one of offer, phase, error and study is set, and none while the study loads.
@Serializable
internal data class ChapterStudyState(
    val bookId: String,
    val chapterNumber: Int,
    val offer: StudyOfferState?,
    val isStarting: Boolean,
    val phase: Int?,
    val error: StudyError?,
    val study: ChapterStudyContentState?,
)
