package com.quare.bibleplanner.core.episodes.data.repository

import com.quare.bibleplanner.core.date.CurrentTimestampProvider
import com.quare.bibleplanner.core.episodes.data.mapper.BookSlugMapper
import com.quare.bibleplanner.core.episodes.domain.repository.EpisodeSeriesAchievementRepository
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.provider.room.dao.SyncedPreferenceDao
import com.quare.bibleplanner.core.provider.room.dao.SyncedPreferenceKeys
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

// Why: kept with the synced preferences, so a series celebrated on one device isn't celebrated again on another.
internal class EpisodeSeriesAchievementRepositoryImpl(
    private val syncedPreferenceDao: SyncedPreferenceDao,
    private val bookSlugMapper: BookSlugMapper,
    private val currentTimestampProvider: CurrentTimestampProvider,
) : EpisodeSeriesAchievementRepository {
    override fun observeCelebratedEpisodeCount(bookId: BookId): Flow<Int?> = syncedPreferenceDao
        .observeValue(toKey(bookId))
        .map { value -> value?.toIntOrNull() }

    override suspend fun markCelebrated(
        bookId: BookId,
        episodeCount: Int,
    ) {
        syncedPreferenceDao.setLocal(
            key = toKey(bookId),
            value = episodeCount.toString(),
            updatedAt = currentTimestampProvider.getCurrentTimestamp(),
        )
    }

    private fun toKey(bookId: BookId): String =
        SyncedPreferenceKeys.EPISODE_SERIES_CELEBRATED_PREFIX + bookSlugMapper.toSlug(bookId)
}
