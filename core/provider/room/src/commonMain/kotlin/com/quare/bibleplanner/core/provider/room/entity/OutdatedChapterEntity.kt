package com.quare.bibleplanner.core.provider.room.entity

import androidx.room3.Entity
import androidx.room3.ForeignKey
import androidx.room3.Index

/*
 * Why: a chapter whose stored text belongs to the content version being replaced. It stays readable until the new
 * text is saved over it, but doesn't count as downloaded, so an update interrupted halfway knows what is left. A table
 * of its own because a mark on verse_texts would rewrite some 31k rows per update.
 */
@Entity(
    tableName = "outdated_chapters",
    primaryKeys = ["bibleVersionId", "chapterId"],
    foreignKeys = [
        ForeignKey(
            entity = BibleVersionEntity::class,
            parentColumns = ["id"],
            childColumns = ["bibleVersionId"],
            onDelete = ForeignKey.CASCADE,
        ),
        ForeignKey(
            entity = ChapterEntity::class,
            parentColumns = ["id"],
            childColumns = ["chapterId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index(value = ["chapterId"])],
)
data class OutdatedChapterEntity(
    val bibleVersionId: String,
    val chapterId: Long,
)
