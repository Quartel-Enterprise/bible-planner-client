package com.quare.bibleplanner.windows.bridge.screen.reader

import kotlinx.serialization.Serializable

// Why: the verses a link opened the reader on, which the app scrolls to once and then reports.
@Serializable
internal data class VerseFocusState(
    val bookId: String,
    val chapterNumber: Int,
    val verseNumbers: List<Int>,
)
