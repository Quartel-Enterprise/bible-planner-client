package com.quare.bibleplanner.windows.bridge.screen.chat

import kotlinx.serialization.Serializable

// Why: a stretch of the text that quotes Scripture, in UTF-16 offsets, which C# counts in too. end is after the last.
@Serializable
internal data class ChatQuoteState(
    val start: Int,
    val end: Int,
)
