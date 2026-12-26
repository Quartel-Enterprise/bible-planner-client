package com.quare.bibleplanner.windows.bridge.screen.study

import kotlinx.serialization.Serializable

// Why: text is null when the selected version doesn't have the verse.
@Serializable
internal data class KeyVerseState(
    val startVerse: Int,
    val endVerse: Int,
    val note: String,
    val text: String?,
)
