package com.quare.bibleplanner.feature.chat.presentation.model

/*
 * Why: a stretch of a message's text that quotes Scripture, as UTF-16 offsets: start is the first one, end is after
 * the last.
 */
data class ChatQuoteUiModel(
    val start: Int,
    val end: Int,
)
