package com.quare.bibleplanner.core.provider.room.entity

import androidx.room3.ColumnInfo
import androidx.room3.Entity

/*
 * Why: keyed by canonical verse coordinates, not VerseEntity.id, to survive version re-downloads
 * and match the backend PK; version is part of it since translations differ. A null color is
 * a removal tombstone with a fresh updatedAtEpochMillis: the sync engine never deletes rows.
 * It also holds the ranges inside a verse (VerseHighlightRangeRow), a table of their own on the backend: when they
 * were added, one more entity took Room's generated onValidateSchema over the JVM's method size limit, which the
 * module's room.validationSplitSize has lifted since. startOffset tells them apart: it is WHOLE_VERSE for a highlight
 * of the whole verse, whose endOffset and quote are null. A query has to filter by it.
 */
@Entity(
    tableName = "verse_highlights",
    primaryKeys = ["bibleVersionId", "bookId", "chapterNumber", "verseNumber", "startOffset"],
)
data class VerseHighlightEntity(
    val bibleVersionId: String,
    val bookId: String,
    val chapterNumber: Int,
    val verseNumber: Int,
    @ColumnInfo(defaultValue = "-1") val startOffset: Int,
    val endOffset: Int?,
    val color: String?,
    val quote: String?,
    val updatedAtEpochMillis: Long,
    val isPendingSync: Boolean,
) {
    companion object {
        const val WHOLE_VERSE = -1
    }
}
