package com.quare.bibleplanner.core.verseannotations.data.mapper

import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.model.book.ChapterRef
import com.quare.bibleplanner.core.provider.room.relation.VerseHighlightRangeRow
import com.quare.bibleplanner.core.verseannotations.data.dto.VerseHighlightRangeDto
import com.quare.bibleplanner.core.verseannotations.domain.model.HighlightColor
import com.quare.bibleplanner.core.verseannotations.domain.model.VerseHighlightRange
import com.quare.bibleplanner.core.verseannotations.domain.model.VerseRef

internal class VerseHighlightRangeMapper(
    private val syncTimestampMapper: SyncTimestampMapper,
) {
    fun toDto(
        userId: String,
        entity: VerseHighlightRangeRow,
    ): VerseHighlightRangeDto = VerseHighlightRangeDto(
        userId = userId,
        bibleVersionId = entity.bibleVersionId,
        bookId = entity.bookId,
        chapterNumber = entity.chapterNumber,
        verseNumber = entity.verseNumber,
        startOffset = entity.startOffset,
        endOffset = entity.endOffset,
        color = entity.color,
        quote = entity.quote,
        updatedAt = syncTimestampMapper.toIso(entity.updatedAtEpochMillis),
    )

    fun toEntity(dto: VerseHighlightRangeDto): VerseHighlightRangeRow = VerseHighlightRangeRow(
        bibleVersionId = dto.bibleVersionId,
        bookId = dto.bookId,
        chapterNumber = dto.chapterNumber,
        verseNumber = dto.verseNumber,
        startOffset = dto.startOffset,
        endOffset = dto.endOffset,
        color = dto.color,
        quote = dto.quote,
        updatedAtEpochMillis = syncTimestampMapper.toEpochMillis(dto.updatedAt),
        isPendingSync = false,
    )

    fun toPendingEntity(
        range: VerseHighlightRange,
        updatedAtEpochMillis: Long,
    ): VerseHighlightRangeRow = VerseHighlightRangeRow(
        bibleVersionId = range.ref.chapter.bibleVersionId,
        bookId = range.ref.chapter.bookId.name,
        chapterNumber = range.ref.chapter.chapterNumber,
        verseNumber = range.ref.verseNumber,
        startOffset = range.startOffset,
        endOffset = range.endOffset,
        color = range.color.key,
        quote = range.quote,
        updatedAtEpochMillis = updatedAtEpochMillis,
        isPendingSync = true,
    )

    // Why: null for a removed range, and for a colour only a newer version of the app knows.
    fun toDomainOrNull(entity: VerseHighlightRangeRow): VerseHighlightRange? = entity.color
        ?.let(HighlightColor::fromKey)
        ?.let { color ->
            VerseHighlightRange(
                ref = toVerseRef(entity),
                startOffset = entity.startOffset,
                endOffset = entity.endOffset,
                color = color,
                quote = entity.quote,
                updatedAtEpochMillis = entity.updatedAtEpochMillis,
            )
        }

    fun toVerseRef(entity: VerseHighlightRangeRow): VerseRef = VerseRef(
        chapter = ChapterRef(
            bibleVersionId = entity.bibleVersionId,
            bookId = BookId.valueOf(entity.bookId),
            chapterNumber = entity.chapterNumber,
        ),
        verseNumber = entity.verseNumber,
    )
}
