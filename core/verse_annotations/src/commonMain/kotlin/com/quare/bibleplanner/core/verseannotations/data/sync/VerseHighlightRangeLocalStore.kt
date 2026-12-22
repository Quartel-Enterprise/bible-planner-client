package com.quare.bibleplanner.core.verseannotations.data.sync

import com.quare.bibleplanner.core.provider.room.dao.VerseHighlightRangeDao
import com.quare.bibleplanner.core.provider.room.relation.VerseHighlightRangeRow
import com.quare.bibleplanner.core.sync.domain.SyncLocalStore
import com.quare.bibleplanner.core.verseannotations.data.dto.VerseHighlightRangeDto
import com.quare.bibleplanner.core.verseannotations.data.mapper.VerseHighlightRangeMapper
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged

internal class VerseHighlightRangeLocalStore(
    private val verseHighlightRangeDao: VerseHighlightRangeDao,
    private val verseHighlightRangeMapper: VerseHighlightRangeMapper,
) : SyncLocalStore<VerseHighlightRangeRow, VerseHighlightRangeDto> {
    // Why: both kinds of highlight share a table, so a write of the other one would restart the push in flight.
    override fun observePending(): Flow<List<VerseHighlightRangeRow>> = verseHighlightRangeDao
        .getPendingSyncRangesFlow()
        .distinctUntilChanged()

    override suspend fun getPending(): List<VerseHighlightRangeRow> = verseHighlightRangeDao.getPendingSyncRanges()

    override suspend fun markSynced(entity: VerseHighlightRangeRow) {
        verseHighlightRangeDao.markRangeSynced(
            bibleVersionId = entity.bibleVersionId,
            bookId = entity.bookId,
            chapterNumber = entity.chapterNumber,
            verseNumber = entity.verseNumber,
            startOffset = entity.startOffset,
            syncedUpdatedAt = entity.updatedAtEpochMillis,
        )
    }

    // Why: a negative start would share the key of the verse's whole-verse highlight row and overwrite its colour.
    override suspend fun applyRemote(dto: VerseHighlightRangeDto) {
        if (dto.startOffset < 0) return
        verseHighlightRangeDao.applyRemoteRange(verseHighlightRangeMapper.toEntity(dto))
    }

    override fun toDto(
        userId: String,
        entity: VerseHighlightRangeRow,
    ): VerseHighlightRangeDto = verseHighlightRangeMapper.toDto(
        userId = userId,
        entity = entity,
    )

    override suspend fun clearLocal() {
        verseHighlightRangeDao.deleteAllRanges()
    }
}
