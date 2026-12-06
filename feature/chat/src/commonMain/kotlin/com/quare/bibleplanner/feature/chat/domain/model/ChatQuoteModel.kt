package com.quare.bibleplanner.feature.chat.domain.model

/*
 * Why: where an answer quotes Scripture, as UTF-16 offsets into its content: start is the first one, end is after
 * the last.
 */
data class ChatQuoteModel(
    val start: Int,
    val end: Int,
    val reference: String?,
)
