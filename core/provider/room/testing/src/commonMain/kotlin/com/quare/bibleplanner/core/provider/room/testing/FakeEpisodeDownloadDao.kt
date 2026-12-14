package com.quare.bibleplanner.core.provider.room.testing

import com.quare.bibleplanner.core.provider.room.dao.EpisodeDownloadDao
import com.quare.bibleplanner.core.provider.room.entity.EpisodeDownloadEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

// Why: an in-memory episode_downloads table that applies the same WHERE clauses as the real queries.
class FakeEpisodeDownloadDao(
    initialRows: List<EpisodeDownloadEntity>,
) : EpisodeDownloadDao {
    val rows = MutableStateFlow(initialRows)

    override fun observeAll(): Flow<List<EpisodeDownloadEntity>> =
        rows.map { current -> current.sortedByDescending(EpisodeDownloadEntity::downloadedAtEpochMillis) }

    override suspend fun getAll(): List<EpisodeDownloadEntity> = rows.value

    override suspend fun find(
        book: String,
        episode: Int,
        language: String,
    ): EpisodeDownloadEntity? = rows.value.firstOrNull { row ->
        row.isKey(
            book = book,
            episode = episode,
            language = language,
        )
    }

    override suspend fun countWithBasePath(basePath: String): Int = rows.value.count { row -> row.basePath == basePath }

    override suspend fun upsert(download: EpisodeDownloadEntity) {
        rows.value = rows.value.filterNot { row ->
            row.isKey(
                book = download.book,
                episode = download.episode,
                language = download.language,
            )
        } + download
    }

    override suspend fun delete(
        book: String,
        episode: Int,
        language: String,
    ) {
        rows.value = rows.value.filterNot { row ->
            row.isKey(
                book = book,
                episode = episode,
                language = language,
            )
        }
    }

    override suspend fun deleteAll() {
        rows.value = emptyList()
    }

    private fun EpisodeDownloadEntity.isKey(
        book: String,
        episode: Int,
        language: String,
    ): Boolean = this.book == book && this.episode == episode && this.language == language
}
