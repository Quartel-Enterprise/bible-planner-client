package com.quare.bibleplanner.core.provider.room.dao

import androidx.room3.Dao
import androidx.room3.Insert
import androidx.room3.OnConflictStrategy
import androidx.room3.Query
import androidx.room3.Transaction
import androidx.room3.Upsert
import com.quare.bibleplanner.core.provider.room.entity.EpisodeProgressEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface EpisodeProgressDao {
    @Query("SELECT * FROM episode_progress WHERE book = :book")
    fun observeBookProgress(book: String): Flow<List<EpisodeProgressEntity>>

    @Query("SELECT * FROM episode_progress")
    fun observeAll(): Flow<List<EpisodeProgressEntity>>

    @Query("SELECT * FROM episode_progress WHERE book = :book AND episode = :episode AND language = :language")
    suspend fun getProgress(
        book: String,
        episode: Int,
        language: String,
    ): EpisodeProgressEntity?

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
     * Why: an episode heard to the end on any device stays heard, so a remote "finished" is kept even
     * over a pending or newer local row, and a remote "unfinished" never clears it.
     */
    @Transaction
    suspend fun applyRemoteProgress(progress: EpisodeProgressEntity) {
        insertProgressIfAbsent(progress)
        updateRemoteProgress(
            book = progress.book,
            episode = progress.episode,
            language = progress.language,
            positionSeconds = progress.positionSeconds,
            isFinished = progress.isFinished,
            remoteUpdatedAt = progress.updatedAtEpochMillis,
        )
        if (progress.isFinished) {
            markFinished(
                book = progress.book,
                episode = progress.episode,
                language = progress.language,
            )
        }
    }

    // Why: read and write in one transaction, so a save racing the end of the episode can't clear "finished".
    @Transaction
    suspend fun saveLocalProgress(progress: EpisodeProgressEntity) {
        val saved = getProgress(
            book = progress.book,
            episode = progress.episode,
            language = progress.language,
        )
        upsertProgress(progress.copy(isFinished = progress.isFinished || saved?.isFinished == true))
    }

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertProgressIfAbsent(progress: EpisodeProgressEntity)

    @Query(
        "UPDATE episode_progress SET positionSeconds = :positionSeconds, isFinished = (isFinished OR :isFinished), " +
            "updatedAtEpochMillis = :remoteUpdatedAt " +
            "WHERE book = :book AND episode = :episode AND language = :language " +
            "AND isPendingSync = 0 AND updatedAtEpochMillis < :remoteUpdatedAt",
    )
    suspend fun updateRemoteProgress(
        book: String,
        episode: Int,
        language: String,
        positionSeconds: Double,
        isFinished: Boolean,
        remoteUpdatedAt: Long,
    )

    @Query(
        "UPDATE episode_progress SET isFinished = 1 " +
            "WHERE book = :book AND episode = :episode AND language = :language",
    )
    suspend fun markFinished(
        book: String,
        episode: Int,
        language: String,
    )

    @Query("DELETE FROM episode_progress")
    suspend fun deleteAll()
}
