package com.quare.bibleplanner.windows.bridge.screen.reader

import kotlinx.serialization.Serializable

// Why: freeStudiesLeft is null while it isn't known, and when a study takes none of them (Pro, one already generated).
@Serializable
internal data class ReaderChapterState(
    val bookId: String,
    val chapterNumber: Int,
    val versionId: String,
    val isRead: Boolean,
    val freeStudiesLeft: Int?,
    val verses: List<VerseState>,
)
