package com.quare.bibleplanner.windows.bridge.screen.readingplan

import kotlinx.serialization.Serializable

@Serializable
internal data class PassageState(
    val bookId: String,
    val chapterRanges: String?,
)
