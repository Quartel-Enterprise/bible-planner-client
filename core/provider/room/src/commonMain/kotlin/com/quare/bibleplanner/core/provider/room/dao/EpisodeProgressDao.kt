package com.quare.bibleplanner.core.provider.room.dao

import androidx.room3.Dao
import androidx.room3.Query
import androidx.room3.Transaction
import androidx.room3.Upsert
import com.quare.bibleplanner.core.provider.room.entity.EpisodeProgressEntity
import com.quare.bibleplanner.core.provider.room.entity.withMergedStamps
import kotlinx.coroutines.flow.Flow

@Dao
interface EpisodeProgressDao {
    @Query("SELECT * FROM episode_progress WHERE book = :book")
    fun observeBookProgress(book: String): Flow<List<EpisodeProgressEntity>>

    @Query("SELECT * FROM episode_progress WHERE book = :book AND episode = :episode AND language = :language")
    suspend fun getProgress(
        book: String,
        episode: Int,
        language: String,
    ): EpisodeProgressEntity?

    @Query("SELECT * FROM episode_progress WHERE book = :book AND episode = :episode")
    suspend fun getEpisodeProgress(
        book: String,
        episode: Int,
    ): List<EpisodeProgressEntity>

    @Upsert
    suspend fun upsertProgress(progress: EpisodeProgressEntity)

    @Query("SELECT * FROM episode_progress WHERE isPendingSync = 1")
    fun getPendingSyncFlow(): Flow<List<EpisodeProgressEntity>>

    @Query("SELECT * FROM episode_progress WHERE isPendingSync = 1")
    suspend fun getPendingSync(): List<EpisodeProgressEntity>

    @Query(
        "UPDATE episode_progress SET isPendingSync = 0 " +
            "WHERE book = :book AND episode = :episode AND language = :language " +
            "AND updatedAtEpochMillis = :syncedUpdatedAt",
    )
    suspend fun markSynced(
        book: String,
        episode: Int,
        language: String,
        syncedUpdatedAt: Long,
    )

    /*
     * Why: the position follows the newest row (Last-Write-Wins, never over a pending one), while "finished" merges
     * from both rows' stamps even over a pending or newer local row: an episode heard on any device stays heard, a
     * "not listened" from any device sticks, and only a finish after it counts again.
     */
    @Transaction
    suspend fun applyRemoteProgress(progress: EpisodeProgressEntity) {
        val saved = getProgress(
            book = progress.book,
            episode = progress.episode,
            language = progress.language,
        )
        val base = when {
            saved == null -> progress

            !saved.isPendingSync && saved.updatedAtEpochMillis < progress.updatedAtEpochMillis -> saved.copy(
                positionSeconds = progress.positionSeconds,
                updatedAtEpochMillis = progress.updatedAtEpochMillis,
            )

            else -> saved
        }
        upsertProgress(
            base.withMergedStamps(
                finishedAt = progress.finishedAtEpochMillis,
                unfinishedAt = progress.unfinishedAtEpochMillis,
            ),
        )
    }

    // Why: read and write in one transaction, so a save racing the end of the episode, or a "not listened", isn't lost.
    @Transaction
    suspend fun saveLocalProgress(progress: EpisodeProgressEntity) {
        val saved = getProgress(
            book = progress.book,
            episode = progress.episode,
            language = progress.language,
        )
        upsertProgress(
            progress
                .copy(
                    finishedAtEpochMillis = saved?.finishedAtEpochMillis,
                    unfinishedAtEpochMillis = saved?.unfinishedAtEpochMillis,
                ).withMergedStamps(
                    finishedAt = progress.finishedAtEpochMillis,
                    unfinishedAt = progress.unfinishedAtEpochMillis,
                ),
        )
    }

    // Why: keeps where the reader stopped, so replaying the episode later still resumes there.
    @Transaction
    suspend fun markLocalFinished(
        book: String,
        episode: Int,
        language: String,
        finishedAt: Long,
    ) {
        val saved = getProgress(
            book = book,
            episode = episode,
            language = language,
        ) ?: EpisodeProgressEntity(
            book = book,
            episode = episode,
            language = language,
            positionSeconds = 0.0,
            isFinished = false,
            updatedAtEpochMillis = finishedAt,
            finishedAtEpochMillis = null,
            unfinishedAtEpochMillis = null,
            isPendingSync = true,
        )
        upsertProgress(
            saved
                .copy(
                    updatedAtEpochMillis = finishedAt,
                    isPendingSync = true,
                ).withMergedStamps(
                    finishedAt = finishedAt,
                    unfinishedAt = null,
                ),
        )
    }

    // Why: every language, since a row finished in any of them still counts the episode as listened.
    @Transaction
    suspend fun markLocalUnfinished(
        book: String,
        episode: Int,
        unfinishedAt: Long,
    ) {
        getEpisodeProgress(
            book = book,
            episode = episode,
        ).forEach { saved ->
            upsertProgress(
                saved
                    .copy(
                        positionSeconds = 0.0,
                        updatedAtEpochMillis = unfinishedAt,
                        isPendingSync = true,
                    ).withMergedStamps(
                        finishedAt = null,
                        unfinishedAt = unfinishedAt,
                    ),
            )
        }
    }

    @Query("DELETE FROM episode_progress")
    suspend fun deleteAll()
}
