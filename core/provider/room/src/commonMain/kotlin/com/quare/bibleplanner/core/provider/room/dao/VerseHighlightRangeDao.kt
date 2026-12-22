package com.quare.bibleplanner.core.provider.room.dao

import androidx.room3.Dao
import androidx.room3.Insert
import androidx.room3.OnConflictStrategy
import androidx.room3.Query
import androidx.room3.Transaction
import androidx.room3.Upsert
import com.quare.bibleplanner.core.provider.room.entity.VerseHighlightEntity
import com.quare.bibleplanner.core.provider.room.relation.NumberedVerseText
import com.quare.bibleplanner.core.provider.room.relation.VerseHighlightRangeRow
import com.quare.bibleplanner.core.provider.room.relation.VerseHighlightRangeWithText
import kotlinx.coroutines.flow.Flow

@Dao
interface VerseHighlightRangeDao {
    @Query(
        "SELECT r.*, $VERSE_TEXT_COLUMN FROM verse_highlights r WHERE r.bibleVersionId = :bibleVersionId " +
            "AND r.bookId = :bookId AND r.chapterNumber = :chapterNumber " +
            "AND r.startOffset >= 0 AND r.color IS NOT NULL ORDER BY r.verseNumber, r.startOffset",
    )
    fun getChapterRangesFlow(
        bibleVersionId: String,
        bookId: String,
        chapterNumber: Int,
    ): Flow<List<VerseHighlightRangeWithText>>

    @Query(
        "SELECT r.*, $VERSE_TEXT_COLUMN FROM verse_highlights r WHERE r.bibleVersionId = :bibleVersionId " +
            "AND r.startOffset >= 0 AND r.color IS NOT NULL " +
            "ORDER BY r.bookId, r.chapterNumber, r.verseNumber, r.startOffset",
    )
    fun getVersionRangesFlow(bibleVersionId: String): Flow<List<VerseHighlightRangeWithText>>

    @Query(
        "SELECT r.*, $VERSE_TEXT_COLUMN FROM verse_highlights r WHERE r.bibleVersionId = :bibleVersionId " +
            "AND r.bookId = :bookId AND r.chapterNumber = :chapterNumber AND r.verseNumber IN (:verseNumbers) " +
            "AND r.startOffset >= 0 AND r.color IS NOT NULL ORDER BY r.verseNumber, r.startOffset",
    )
    suspend fun getRanges(
        bibleVersionId: String,
        bookId: String,
        chapterNumber: Int,
        verseNumbers: List<Int>,
    ): List<VerseHighlightRangeWithText>

    @Query(
        "SELECT verses.number AS verseNumber, verse_texts.text AS text FROM verse_texts " +
            "INNER JOIN verses ON verses.id = verse_texts.verseId " +
            "INNER JOIN chapters ON chapters.id = verses.chapterId " +
            "WHERE verse_texts.bibleVersionId = :bibleVersionId AND chapters.bookId = :bookId " +
            "AND chapters.number = :chapterNumber AND verses.number BETWEEN :firstVerse AND :lastVerse " +
            "ORDER BY verses.number",
    )
    suspend fun getVerseTexts(
        bibleVersionId: String,
        bookId: String,
        chapterNumber: Int,
        firstVerse: Int,
        lastVerse: Int,
    ): List<NumberedVerseText>

    @Query("SELECT * FROM verse_highlights WHERE startOffset >= 0 AND color = :color")
    suspend fun getRangesByColor(color: String): List<VerseHighlightRangeRow>

    @Upsert(entity = VerseHighlightEntity::class)
    suspend fun upsertRanges(ranges: List<VerseHighlightRangeRow>)

    @Query("SELECT * FROM verse_highlights WHERE startOffset >= 0 AND isPendingSync = 1")
    fun getPendingSyncRangesFlow(): Flow<List<VerseHighlightRangeRow>>

    @Query("SELECT * FROM verse_highlights WHERE startOffset >= 0 AND isPendingSync = 1")
    suspend fun getPendingSyncRanges(): List<VerseHighlightRangeRow>

    @Query(
        "UPDATE verse_highlights SET isPendingSync = 0 WHERE bibleVersionId = :bibleVersionId " +
            "AND bookId = :bookId AND chapterNumber = :chapterNumber AND verseNumber = :verseNumber " +
            "AND startOffset = :startOffset AND updatedAtEpochMillis = :syncedUpdatedAt",
    )
    suspend fun markRangeSynced(
        bibleVersionId: String,
        bookId: String,
        chapterNumber: Int,
        verseNumber: Int,
        startOffset: Int,
        syncedUpdatedAt: Long,
    )

    /*
     * Why: Last-Write-Wins; insert only unseen ranges and update only non-pending rows
     * with a strictly newer remote change, so the echo of our own push is a no-op.
     */
    @Transaction
    suspend fun applyRemoteRange(range: VerseHighlightRangeRow) {
        insertRangeIfAbsent(range)
        updateRemoteRange(
            bibleVersionId = range.bibleVersionId,
            bookId = range.bookId,
            chapterNumber = range.chapterNumber,
            verseNumber = range.verseNumber,
            startOffset = range.startOffset,
            endOffset = range.endOffset,
            color = range.color,
            quote = range.quote,
            remoteUpdatedAt = range.updatedAtEpochMillis,
        )
    }

    @Insert(
        entity = VerseHighlightEntity::class,
        onConflict = OnConflictStrategy.IGNORE,
    )
    suspend fun insertRangeIfAbsent(range: VerseHighlightRangeRow)

    @Query(
        "UPDATE verse_highlights SET endOffset = :endOffset, color = :color, quote = :quote, " +
            "updatedAtEpochMillis = :remoteUpdatedAt " +
            "WHERE bibleVersionId = :bibleVersionId AND bookId = :bookId " +
            "AND chapterNumber = :chapterNumber AND verseNumber = :verseNumber AND startOffset = :startOffset " +
            "AND isPendingSync = 0 AND updatedAtEpochMillis < :remoteUpdatedAt",
    )
    suspend fun updateRemoteRange(
        bibleVersionId: String,
        bookId: String,
        chapterNumber: Int,
        verseNumber: Int,
        startOffset: Int,
        endOffset: Int,
        color: String?,
        quote: String,
        remoteUpdatedAt: Long,
    )

    // Why: logout wipe; deleting rows here must not schedule a push to the backend.
    @Query("DELETE FROM verse_highlights WHERE startOffset >= 0")
    suspend fun deleteAllRanges()

    private companion object {
        const val VERSE_TEXT_COLUMN = "(SELECT t.text FROM chapters c INNER JOIN verses v ON v.chapterId = c.id " +
            "INNER JOIN verse_texts t ON t.verseId = v.id WHERE c.bookId = r.bookId AND c.number = r.chapterNumber " +
            "AND v.number = r.verseNumber AND t.bibleVersionId = r.bibleVersionId) AS verseText"
    }
}
