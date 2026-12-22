package com.quare.bibleplanner.core.verseannotations.data.mapper

import com.quare.bibleplanner.core.provider.room.entity.VerseHighlightEntity
import com.quare.bibleplanner.core.verseannotations.data.dto.VerseHighlightDto
import com.quare.bibleplanner.core.verseannotations.domain.model.HighlightColor
import com.quare.bibleplanner.core.verseannotations.domain.model.VerseRef

internal class VerseHighlightMapper(
    private val syncTimestampMapper: SyncTimestampMapper,
) {
    fun toDto(
        userId: String,
        entity: VerseHighlightEntity,
    ): VerseHighlightDto = VerseHighlightDto(
        userId = userId,
        bibleVersionId = entity.bibleVersionId,
        bookId = entity.bookId,
        chapterNumber = entity.chapterNumber,
        verseNumber = entity.verseNumber,
        color = entity.color,
        updatedAt = syncTimestampMapper.toIso(entity.updatedAtEpochMillis),
    )

    fun toEntity(dto: VerseHighlightDto): VerseHighlightEntity = VerseHighlightEntity(
        bibleVersionId = dto.bibleVersionId,
        bookId = dto.bookId,
        chapterNumber = dto.chapterNumber,
        verseNumber = dto.verseNumber,
        startOffset = VerseHighlightEntity.WHOLE_VERSE,
        endOffset = null,
        color = dto.color,
        quote = null,
        updatedAtEpochMillis = syncTimestampMapper.toEpochMillis(dto.updatedAt),
        isPendingSync = false,
    )

    fun toPendingEntity(
        ref: VerseRef,
        color: HighlightColor?,
        updatedAtEpochMillis: Long,
    ): VerseHighlightEntity = VerseHighlightEntity(
        bibleVersionId = ref.chapter.bibleVersionId,
        bookId = ref.chapter.bookId.name,
        chapterNumber = ref.chapter.chapterNumber,
        verseNumber = ref.verseNumber,
        startOffset = VerseHighlightEntity.WHOLE_VERSE,
        endOffset = null,
        color = color?.key,
        quote = null,
        updatedAtEpochMillis = updatedAtEpochMillis,
        isPendingSync = true,
    )
}
