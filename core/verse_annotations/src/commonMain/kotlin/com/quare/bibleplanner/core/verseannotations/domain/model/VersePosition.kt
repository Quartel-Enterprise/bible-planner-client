package com.quare.bibleplanner.core.verseannotations.domain.model

// Why: the offset is a UTF-16 code unit into the verse text exactly as stored, never trimmed.
data class VersePosition(
    val verseNumber: Int,
    val offset: Int,
)
