package com.quare.bibleplanner.core.books.domain.reference

// Why: the ordinal sits in bookKey as a leading digit too ("1 João" → "1joao"), so keys compare in one step.
internal data class ParsedScriptureReference(
    val bookKey: String,
    val ordinal: Int?,
    val chapterNumber: Int,
    val startVerse: Int?,
    val endVerse: Int?,
)
