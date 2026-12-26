package com.quare.bibleplanner.windows.bridge.screen.study

import kotlinx.serialization.Serializable

@Serializable
internal data class StudyReferenceState(
    val bookId: String,
    val chapterNumber: Int,
    val startVerse: Int,
    val endVerse: Int,
)
