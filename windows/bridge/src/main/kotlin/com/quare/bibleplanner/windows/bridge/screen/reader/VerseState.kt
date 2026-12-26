package com.quare.bibleplanner.windows.bridge.screen.reader

import kotlinx.serialization.Serializable

// Why: heading is the title of the section the verse starts.
@Serializable
internal data class VerseState(
    val number: Int,
    val heading: String?,
    val text: String,
)
