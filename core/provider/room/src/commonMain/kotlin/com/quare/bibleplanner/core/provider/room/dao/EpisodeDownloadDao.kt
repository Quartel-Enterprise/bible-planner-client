package com.quare.bibleplanner.core.provider.room.dao

import androidx.room3.Dao
import androidx.room3.Query
import androidx.room3.Upsert
import com.quare.bibleplanner.core.provider.room.entity.EpisodeDownloadEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface EpisodeDownloadDao {
    @Query("SELECT * FROM episode_downloads ORDER BY downloadedAtEpochMillis DESC")
    fun observeAll(): Flow<List<EpisodeDownloadEntity>>

    @Query("SELECT * FROM episode_downloads")
    suspend fun getAll(): List<EpisodeDownloadEntity>

    @Query("SELECT * FROM episode_downloads WHERE book = :book AND episode = :episode AND language = :language")
    suspend fun find(
        book: String,
        episode: Int,
        language: String,
    ): EpisodeDownloadEntity?

    @Query("SELECT COUNT(*) FROM episode_downloads WHERE basePath = :basePath")
    suspend fun countWithBasePath(basePath: String): Int

    @Upsert
    suspend fun upsert(download: EpisodeDownloadEntity)

    @Query("DELETE FROM episode_downloads WHERE book = :book AND episode = :episode AND language = :language")
    suspend fun delete(
        book: String,
        episode: Int,
        language: String,
    )

    @Query("DELETE FROM episode_downloads")
    suspend fun deleteAll()
}
