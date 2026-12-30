package com.quare.bibleplanner.windows.bridge.screen.reader

import kotlinx.serialization.Serializable

@Serializable
internal data class ReaderChapterState(
    val bookId: String,
    val chapterNumber: Int,
    val versionId: String,
    val isRead: Boolean,
    val freeStudiesLeft: Int?,
    val verses: List<VerseState>,
)
