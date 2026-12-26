package com.quare.bibleplanner.windows.bridge.screen.study

import kotlinx.serialization.Serializable

// Why: a chapter and its summary, a fact and its value, or a question and its answer.
@Serializable
internal data class StudyEntryState(
    val title: String,
    val text: String,
)
