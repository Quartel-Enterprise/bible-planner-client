package com.quare.bibleplanner.core.episodes.data.mapper

private val quotationMarks = listOf(
    '“' to '”',
    '«' to '»',
    '"' to '"',
)

/*
 * Why: every app draws a quote between its own marks, so a text that already comes with them would show two pairs. One
 * with more marks inside keeps them all: its first and last may not be a pair ("Yes", he said, "no").
 */
internal fun String.toUnquotedText(): String {
    val text = trim()
    val (open, close) = quotationMarks.firstOrNull { (open, close) ->
        text.length > 1 && text.first() == open && text.last() == close
    } ?: return this
    val inner = text.substring(1, text.lastIndex)
    return if (open in inner || close in inner) this else inner.trim()
}
