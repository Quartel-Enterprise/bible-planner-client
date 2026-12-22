package com.quare.bibleplanner.core.verseannotations.fake

import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.model.book.ChapterRef
import com.quare.bibleplanner.core.provider.room.dao.VerseHighlightRangeDao
import com.quare.bibleplanner.core.provider.room.relation.NumberedVerseText
import com.quare.bibleplanner.core.provider.room.relation.VerseHighlightRangeRow
import com.quare.bibleplanner.core.provider.room.relation.VerseHighlightRangeWithText
import com.quare.bibleplanner.core.verseannotations.domain.model.VerseRef
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map

internal class FakeVerseHighlightRangeDao(
    initialRows: List<VerseHighlightRangeRow> = emptyList(),
    initialTexts: Map<VerseRef, String> = emptyMap(),
) : VerseHighlightRangeDao {
    val rows = MutableStateFlow(initialRows)
    val texts = MutableStateFlow(initialTexts)
    var upsertCalls: Int = 0
        private set

    override fun getChapterRangesFlow(
        bibleVersionId: String,
        bookId: String,
        chapterNumber: Int,
    ): Flow<List<VerseHighlightRangeWithText>> = observeColored { row ->
        row.bibleVersionId == bibleVersionId && row.bookId == bookId && row.chapterNumber == chapterNumber
    }

    override fun getVersionRangesFlow(bibleVersionId: String): Flow<List<VerseHighlightRangeWithText>> =
        observeColored { row -> row.bibleVersionId == bibleVersionId }

    override suspend fun getRanges(
        bibleVersionId: String,
        bookId: String,
        chapterNumber: Int,
        verseNumbers: List<Int>,
    ): List<VerseHighlightRangeWithText> = rows.value
        .filter { row ->
            row.bibleVersionId == bibleVersionId &&
                row.bookId == bookId &&
                row.chapterNumber == chapterNumber &&
                row.verseNumber in verseNumbers
        }.toColoredWithText(texts.value)

    override suspend fun getVerseTexts(
        bibleVersionId: String,
        bookId: String,
        chapterNumber: Int,
        firstVerse: Int,
        lastVerse: Int,
    ): List<NumberedVerseText> = texts.value
        .filterKeys { ref ->
            ref.chapter.bibleVersionId == bibleVersionId &&
                ref.chapter.bookId.name == bookId &&
                ref.chapter.chapterNumber == chapterNumber &&
                ref.verseNumber in firstVerse..lastVerse
        }.map { (ref, text) ->
            NumberedVerseText(
                verseNumber = ref.verseNumber,
                text = text,
            )
        }.sortedBy { it.verseNumber }

    override suspend fun getRangesByColor(color: String): List<VerseHighlightRangeRow> =
        rows.value.filter { it.color == color }

    override suspend fun upsertRanges(ranges: List<VerseHighlightRangeRow>) {
        upsertCalls++
        // One by one, as Room does: a key that comes twice keeps the last one.
        ranges.forEach { range ->
            rows.value = rows.value.filterNot { it.sameKey(range) } + range
        }
    }

    override fun getPendingSyncRangesFlow(): Flow<List<VerseHighlightRangeRow>> =
        rows.map { current -> current.filter { it.isPendingSync } }

    override suspend fun getPendingSyncRanges(): List<VerseHighlightRangeRow> = rows.value.filter { it.isPendingSync }

    override suspend fun markRangeSynced(
        bibleVersionId: String,
        bookId: String,
        chapterNumber: Int,
        verseNumber: Int,
        startOffset: Int,
        syncedUpdatedAt: Long,
    ) {
        rows.value = rows.value.map { row ->
            val isTarget = row.bibleVersionId == bibleVersionId &&
                row.bookId == bookId &&
                row.chapterNumber == chapterNumber &&
                row.verseNumber == verseNumber &&
                row.startOffset == startOffset &&
                row.updatedAtEpochMillis == syncedUpdatedAt
            if (isTarget) row.copy(isPendingSync = false) else row
        }
    }

    override suspend fun insertRangeIfAbsent(range: VerseHighlightRangeRow) {
        if (rows.value.none { it.sameKey(range) }) rows.value = rows.value + range
    }

    override suspend fun updateRemoteRange(
        bibleVersionId: String,
        bookId: String,
        chapterNumber: Int,
        verseNumber: Int,
        startOffset: Int,
        endOffset: Int,
        color: String?,
        quote: String,
        remoteUpdatedAt: Long,
    ) {
        rows.value = rows.value.map { row ->
            val isTarget = row.bibleVersionId == bibleVersionId &&
                row.bookId == bookId &&
                row.chapterNumber == chapterNumber &&
                row.verseNumber == verseNumber &&
                row.startOffset == startOffset &&
                !row.isPendingSync &&
                row.updatedAtEpochMillis < remoteUpdatedAt
            if (isTarget) {
                row.copy(
                    endOffset = endOffset,
                    color = color,
                    quote = quote,
                    updatedAtEpochMillis = remoteUpdatedAt,
                )
            } else {
                row
            }
        }
    }

    override suspend fun deleteAllRanges() {
        rows.value = emptyList()
    }

    private fun observeColored(
        isIncluded: (VerseHighlightRangeRow) -> Boolean,
    ): Flow<List<VerseHighlightRangeWithText>> = combine(rows, texts) { currentRows, currentTexts ->
        currentRows.filter(isIncluded).toColoredWithText(currentTexts)
    }

    private fun List<VerseHighlightRangeRow>.toColoredWithText(
        currentTexts: Map<VerseRef, String>,
    ): List<VerseHighlightRangeWithText> = filter { it.color != null }
        .sortedWith(
            compareBy(VerseHighlightRangeRow::bookId)
                .thenBy(VerseHighlightRangeRow::chapterNumber)
                .thenBy(VerseHighlightRangeRow::verseNumber)
                .thenBy(VerseHighlightRangeRow::startOffset),
        ).map { row ->
            VerseHighlightRangeWithText(
                range = row,
                verseText = currentTexts[row.toVerseRef()],
            )
        }

    private fun VerseHighlightRangeRow.toVerseRef(): VerseRef = VerseRef(
        chapter = ChapterRef(
            bibleVersionId = bibleVersionId,
            bookId = BookId.valueOf(bookId),
            chapterNumber = chapterNumber,
        ),
        verseNumber = verseNumber,
    )

    private fun VerseHighlightRangeRow.sameKey(other: VerseHighlightRangeRow): Boolean =
        toVerseRef() == other.toVerseRef() && startOffset == other.startOffset
}
