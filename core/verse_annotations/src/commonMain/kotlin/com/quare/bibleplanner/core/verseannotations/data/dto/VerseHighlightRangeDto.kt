package com.quare.bibleplanner.core.verseannotations.data.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/*
 * Why: a null color is the tombstone of a removed range. The start offset is part of the remote key, so a range whose
 * start moves is another row, and the old one is removed by its tombstone.
 */
@Serializable
internal data class VerseHighlightRangeDto(
    @SerialName("user_id") val userId: String,
    @SerialName("bible_version_id") val bibleVersionId: String,
    @SerialName("book_id") val bookId: String,
    @SerialName("chapter_number") val chapterNumber: Int,
    @SerialName("verse_number") val verseNumber: Int,
    @SerialName("start_offset") val startOffset: Int,
    @SerialName("end_offset") val endOffset: Int,
    @SerialName("color") val color: String?,
    @SerialName("quote") val quote: String,
    @SerialName("updated_at") val updatedAt: String,
)
