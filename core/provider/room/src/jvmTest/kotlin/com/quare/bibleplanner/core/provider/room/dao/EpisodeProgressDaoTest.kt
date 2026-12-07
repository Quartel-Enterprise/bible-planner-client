package com.quare.bibleplanner.core.provider.room.dao

import com.quare.bibleplanner.core.provider.room.createInMemoryDatabase
import com.quare.bibleplanner.core.provider.room.db.AppDatabase
import com.quare.bibleplanner.core.provider.room.entity.EpisodeProgressEntity
import kotlinx.coroutines.test.runTest
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals

internal class EpisodeProgressDaoTest {
    private lateinit var database: AppDatabase
    private lateinit var dao: EpisodeProgressDao

    @BeforeTest
    fun setUp() {
        database = createInMemoryDatabase()
        dao = database.episodeProgressDao()
    }

    @AfterTest
    fun tearDown() {
        database.close()
    }

    @Test
    fun `GIVEN no row WHEN a remote progress arrives THEN inserts it as synced`() = runTest {
        // Given
        val remote = progress(
            positionSeconds = 120.0,
            isFinished = false,
            updatedAt = NEWER,
            isPendingSync = false,
        )

        // When
        dao.applyRemoteProgress(remote)

        // Then
        assertEquals(remote, getRow())
    }

    @Test
    fun `GIVEN a pending row WHEN a newer finished remote progress arrives THEN keeps the position and finishes it`() =
        runTest {
            // Given
            val local = progress(
                positionSeconds = 60.0,
                isFinished = false,
                updatedAt = OLDER,
                isPendingSync = true,
            )
            dao.upsertProgress(local)

            // When
            dao.applyRemoteProgress(
                progress(
                    positionSeconds = 300.0,
                    isFinished = true,
                    updatedAt = NEWER,
                    isPendingSync = false,
                ),
            )

            // Then
            assertEquals(local.copy(isFinished = true), getRow())
        }

    @Test
    fun `GIVEN a finished synced row WHEN a newer unfinished remote progress arrives THEN moves and stays finished`() =
        runTest {
            // Given
            dao.upsertProgress(
                progress(
                    positionSeconds = 600.0,
                    isFinished = true,
                    updatedAt = OLDER,
                    isPendingSync = false,
                ),
            )

            // When
            dao.applyRemoteProgress(
                progress(
                    positionSeconds = 30.0,
                    isFinished = false,
                    updatedAt = NEWER,
                    isPendingSync = false,
                ),
            )

            // Then
            assertEquals(
                progress(
                    positionSeconds = 30.0,
                    isFinished = true,
                    updatedAt = NEWER,
                    isPendingSync = false,
                ),
                getRow(),
            )
        }

    @Test
    fun `GIVEN a finished row WHEN saving an unfinished local progress THEN saves the position and stays finished`() =
        runTest {
            // Given
            dao.upsertProgress(
                progress(
                    positionSeconds = 600.0,
                    isFinished = true,
                    updatedAt = OLDER,
                    isPendingSync = false,
                ),
            )

            // When
            dao.saveLocalProgress(
                progress(
                    positionSeconds = 10.0,
                    isFinished = false,
                    updatedAt = NEWER,
                    isPendingSync = true,
                ),
            )

            // Then
            assertEquals(
                progress(
                    positionSeconds = 10.0,
                    isFinished = true,
                    updatedAt = NEWER,
                    isPendingSync = true,
                ),
                getRow(),
            )
        }

    private suspend fun getRow(): EpisodeProgressEntity? = dao.getProgress(
        book = BOOK,
        episode = EPISODE,
        language = LANGUAGE,
    )

    private fun progress(
        positionSeconds: Double,
        isFinished: Boolean,
        updatedAt: Long,
        isPendingSync: Boolean,
    ): EpisodeProgressEntity = EpisodeProgressEntity(
        book = BOOK,
        episode = EPISODE,
        language = LANGUAGE,
        positionSeconds = positionSeconds,
        isFinished = isFinished,
        updatedAtEpochMillis = updatedAt,
        isPendingSync = isPendingSync,
    )

    private companion object {
        const val BOOK = "genesis"
        const val EPISODE = 1
        const val LANGUAGE = "pt-BR"
        const val OLDER = 1_000L
        const val NEWER = 2_000L
    }
}
