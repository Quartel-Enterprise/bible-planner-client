package com.quare.bibleplanner.core.provider.room.testing

import com.quare.bibleplanner.core.provider.room.dao.EpisodeProgressDao
import com.quare.bibleplanner.core.provider.room.entity.EpisodeProgressEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

// Why: an in-memory episode_progress table that applies the same WHERE clauses as the real queries.
class FakeEpisodeProgressDao(
    initialRows: List<EpisodeProgressEntity>,
) : EpisodeProgressDao {
    val rows = MutableStateFlow(initialRows)
    val upserts = mutableListOf<EpisodeProgressEntity>()

    override fun observeBookProgress(book: String): Flow<List<EpisodeProgressEntity>> =
        rows.map { current -> current.filter { row -> row.book == book } }

    override suspend fun getProgress(
        book: String,
        episode: Int,
        language: String,
    ): EpisodeProgressEntity? = rows.value.firstOrNull { row ->
        row.isKey(
            book = book,
            episode = episode,
            language = language,
        )
    }

    override suspend fun getEpisodeProgress(
        book: String,
        episode: Int,
    ): List<EpisodeProgressEntity> = rows.value.filter { row -> row.book == book && row.episode == episode }

    override suspend fun upsertProgress(progress: EpisodeProgressEntity) {
        upserts += progress
        rows.value = rows.value.filterNot { row ->
            row.isKey(
                book = progress.book,
                episode = progress.episode,
                language = progress.language,
            )
        } + progress
    }

    override fun getPendingSyncFlow(): Flow<List<EpisodeProgressEntity>> =
        rows.map { current -> current.filter(EpisodeProgressEntity::isPendingSync) }

    override suspend fun getPendingSync(): List<EpisodeProgressEntity> =
        rows.value.filter(EpisodeProgressEntity::isPendingSync)

    override suspend fun markSynced(
        book: String,
        episode: Int,
        language: String,
        syncedUpdatedAt: Long,
    ) {
        rows.value = rows.value.map { row ->
            val isSyncedVersion = row.isKey(
                book = book,
                episode = episode,
                language = language,
            ) &&
                row.updatedAtEpochMillis == syncedUpdatedAt
            if (isSyncedVersion) row.copy(isPendingSync = false) else row
        }
    }

    override suspend fun deleteAll() {
        rows.value = emptyList()
    }

    private fun EpisodeProgressEntity.isKey(
        book: String,
        episode: Int,
        language: String,
    ): Boolean = this.book == book && this.episode == episode && this.language == language
}
