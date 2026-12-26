package com.quare.bibleplanner.windows.bridge.screen.reader

import kotlinx.serialization.Serializable

// Why: a point in a verse's text, as the app's text layout gives it; the shared code finds the word there.
@Serializable
internal data class WordPosition(
    val verseNumber: Int,
    val offset: Int,
)
