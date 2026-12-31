package com.quare.bibleplanner.core.episodes.data.mapper

private val quotationMarks = listOf(
    '“' to '”',
    '«' to '»',
    '"' to '"',
    '‘' to '’',
)
private const val PUNCTUATION_AFTER_QUOTE = ".,;:"

/*
 * Why: every app draws a quote between its own marks, so a text that already comes with them would show two pairs. One
 * with more marks inside keeps them all: its first and last may not be a pair ("Yes", he said, "no").
 */
internal fun String.toUnquotedText(): String {
    val text = trim()
    // Why: a text may put its full stop after the closing mark, and it stays, now inside the app's own.
    val quoted = text.trimEnd { char -> char in PUNCTUATION_AFTER_QUOTE }
    val (open, close) = quotationMarks.firstOrNull { (open, close) ->
        quoted.length > 1 && quoted.first() == open && quoted.last() == close
    } ?: return this
    val inner = quoted.substring(1, quoted.lastIndex)
    return if (open in inner || close in inner) this else inner.trim() + text.removePrefix(quoted)
}
