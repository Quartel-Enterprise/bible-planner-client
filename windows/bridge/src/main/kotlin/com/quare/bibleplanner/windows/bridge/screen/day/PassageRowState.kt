package com.quare.bibleplanner.windows.bridge.screen.day

import kotlinx.serialization.Serializable

// Why: a chapter of the day, or a whole book when chapterNumber is null. The app sends a row's events by its index.
@Serializable
internal data class PassageRowState(
    val bookId: String,
    val chapterNumber: Int?,
    val startVerse: Int?,
    val endVerse: Int?,
    val isRead: Boolean,
)
