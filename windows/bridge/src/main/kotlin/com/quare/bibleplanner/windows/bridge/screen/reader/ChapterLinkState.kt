package com.quare.bibleplanner.windows.bridge.screen.reader

import kotlinx.serialization.Serializable

@Serializable
internal data class ChapterLinkState(
    val bookId: String,
    val chapterNumber: Int,
)
