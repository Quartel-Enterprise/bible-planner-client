package com.quare.bibleplanner.core.covers.data.repository

import com.quare.bibleplanner.core.covers.domain.repository.BookFinaleRepository
import com.quare.bibleplanner.core.date.CurrentTimestampProvider
import com.quare.bibleplanner.core.episodes.domain.usecase.FindEpisodeBookId
import com.quare.bibleplanner.core.episodes.domain.usecase.GetEpisodeBookSlug
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.provider.room.dao.SyncedPreferenceDao
import com.quare.bibleplanner.core.provider.room.dao.SyncedPreferenceKeys
import com.quare.bibleplanner.core.provider.room.entity.SyncedPreferenceEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

// Why: kept with the synced preferences, so a finale seen on one device doesn't play again on another.
internal class BookFinaleRepositoryImpl(
    private val syncedPreferenceDao: SyncedPreferenceDao,
    private val getBookSlug: GetEpisodeBookSlug,
    private val findBookId: FindEpisodeBookId,
    private val currentTimestampProvider: CurrentTimestampProvider,
) : BookFinaleRepository {
    override fun observeSeenCompletions(): Flow<Map<BookId, Long>> = syncedPreferenceDao
        .observeByPrefix(SyncedPreferenceKeys.BOOK_FINALE_SEEN_PREFIX)
        .map { preferences -> preferences.mapNotNull(::mapSeenCompletionOrNull).toMap() }
        .distinctUntilChanged()

    override suspend fun markSeen(
        bookId: BookId,
        completedAt: Long,
    ) {
        val key = SyncedPreferenceKeys.BOOK_FINALE_SEEN_PREFIX + getBookSlug(bookId)
        // Why: a device whose chapters are behind must not replace what was seen of a later completion.
        val seenCompletedAt = syncedPreferenceDao.observeValue(key).first()?.toLongOrNull()
        if (seenCompletedAt != null && seenCompletedAt >= completedAt) return
        syncedPreferenceDao.setLocal(
            key = key,
            value = completedAt.toString(),
            updatedAt = currentTimestampProvider.getCurrentTimestamp(),
        )
    }

    private fun mapSeenCompletionOrNull(preference: SyncedPreferenceEntity): Pair<BookId, Long>? {
        val bookId = findBookId(preference.key.removePrefix(SyncedPreferenceKeys.BOOK_FINALE_SEEN_PREFIX))
        val completedAt = preference.value.toLongOrNull()
        return if (bookId != null && completedAt != null) bookId to completedAt else null
    }
}
