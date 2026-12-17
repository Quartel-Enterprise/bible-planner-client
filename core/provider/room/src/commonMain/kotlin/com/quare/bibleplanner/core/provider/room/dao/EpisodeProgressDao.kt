package com.quare.bibleplanner.core.provider.room.dao

import androidx.room3.Dao
import androidx.room3.Query
import androidx.room3.Transaction
import androidx.room3.Upsert
import com.quare.bibleplanner.core.provider.room.entity.EpisodeProgressEntity
import com.quare.bibleplanner.core.provider.room.entity.findStampAfter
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
                    // Why: a mark may stamp the row ahead of this clock; a save behind it would lose to sync.
                    updatedAtEpochMillis = findStampAfter(
                        now = progress.updatedAtEpochMillis,
                        saved = null,
                        updatedAt = saved?.updatedAtEpochMillis,
                    ),
                    finishedAtEpochMillis = saved?.finishedAtEpochMillis,
                    unfinishedAtEpochMillis = saved?.unfinishedAtEpochMillis,
                ).withMergedStamps(
                    finishedAt = progress.finishedAtEpochMillis?.let { finishedAt ->
                        findStampAfter(
                            now = finishedAt,
                            saved = saved?.unfinishedAtEpochMillis,
                            updatedAt = null,
                        )
                    },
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
        val existing = getProgress(
            book = book,
            episode = episode,
            language = language,
        )
        val stamp = findStampAfter(
            now = finishedAt,
            saved = existing?.unfinishedAtEpochMillis,
            updatedAt = existing?.updatedAtEpochMillis,
        )
        val saved = existing ?: EpisodeProgressEntity(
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
                    updatedAtEpochMillis = stamp,
                    isPendingSync = true,
                ).withMergedStamps(
                    finishedAt = stamp,
                    unfinishedAt = null,
                ),
        )
    }

    /*
     * Why: every language, since a row finished in any of them still counts the episode as listened; the position
     * stays, so the episode still resumes where the reader stopped. Only a row that was finished looks newer, so
     * Continue still follows the language last heard rather than an old row in another one.
     */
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
            val stamp = findStampAfter(
                now = unfinishedAt,
                saved = saved.finishedAtEpochMillis,
                updatedAt = saved.updatedAtEpochMillis,
            )
            upsertProgress(
                saved
                    .copy(
                        updatedAtEpochMillis = if (saved.isFinished) stamp else saved.updatedAtEpochMillis,
                        isPendingSync = true,
                    ).withMergedStamps(
                        finishedAt = null,
                        unfinishedAt = stamp,
                    ),
            )
        }
    }

    @Query("DELETE FROM episode_progress")
    suspend fun deleteAll()
}
