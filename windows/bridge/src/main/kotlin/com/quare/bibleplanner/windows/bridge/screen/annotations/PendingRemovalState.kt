package com.quare.bibleplanner.windows.bridge.screen.annotations

import kotlinx.serialization.Serializable

@Serializable
internal data class PendingRemovalState(
    val bookId: String,
    val chapterNumber: Int,
    val verseNumbers: String,
)
