package com.quare.bibleplanner.core.model.aicontent

import kotlinx.serialization.Serializable

// Why: key is what the backend and the analytics call it.
@Serializable
enum class AiContentSource(
    val key: String,
) {
    CHAT("ai_chat"),
    DAY_STUDY("day_study"),
    CHAPTER_STUDY("chapter_study"),
}
