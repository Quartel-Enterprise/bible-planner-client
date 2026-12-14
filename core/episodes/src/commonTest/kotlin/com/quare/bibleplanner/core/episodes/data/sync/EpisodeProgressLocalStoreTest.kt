package com.quare.bibleplanner.core.episodes.data.sync

import com.quare.bibleplanner.core.episodes.data.dto.EpisodeProgressDto
import com.quare.bibleplanner.core.episodes.data.mapper.EpisodeLanguageMapper
import com.quare.bibleplanner.core.episodes.data.mapper.EpisodeProgressMapper
import com.quare.bibleplanner.core.provider.room.entity.EpisodeProgressEntity
import com.quare.bibleplanner.core.provider.room.testing.FakeEpisodeProgressDao
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

internal class EpisodeProgressLocalStoreTest {
    private lateinit var store: EpisodeProgressLocalStore
    private lateinit var dao: FakeEpisodeProgressDao

    @Test
    fun `GIVEN pending and synced rows WHEN getting the pending ones THEN returns only the pending`() = runTest {
        // Given
        prepareScenario(
            rows = listOf(
                entity(
                    updatedAtEpochMillis = OLDER,
                    isPendingSync = true,
                ),
                entity(
                    updatedAtEpochMillis = OLDER,
                    isPendingSync = false,
                ).copy(episode = 2),
            ),
        )

        // When
        val pending = store.getPending()

        // Then
        assertEquals(listOf(1), pending.map(EpisodeProgressEntity::episode))
    }

    @Test
    fun `GIVEN pending and synced rows WHEN observing the pending ones THEN emits only the pending`() = runTest {
        // Given
        prepareScenario(
            rows = listOf(
                entity(
                    updatedAtEpochMillis = OLDER,
                    isPendingSync = false,
                ),
                entity(
                    updatedAtEpochMillis = OLDER,
                    isPendingSync = true,
                ).copy(episode = 2),
            ),
        )

        // When
        val pending = store.observePending().first()

        // Then
        assertEquals(listOf(2), pending.map(EpisodeProgressEntity::episode))
    }

    @Test
    fun `GIVEN a row unchanged since it was pushed WHEN marking it synced THEN it is no longer pending`() = runTest {
        // Given
        val pushed = entity(
            updatedAtEpochMillis = OLDER,
            isPendingSync = true,
        )
        prepareScenario(rows = listOf(pushed))

        // When
        store.markSynced(pushed)

        // Then
        assertEquals(
            false,
            dao.rows.value
                .single()
                .isPendingSync,
        )
    }

    @Test
    fun `GIVEN a row saved again after it was pushed WHEN marking the old push synced THEN it stays pending`() =
        runTest {
            // Given
            prepareScenario(
                rows = listOf(
                    entity(
                        updatedAtEpochMillis = NEWER,
                        isPendingSync = true,
                    ),
                ),
            )

            // When
            store.markSynced(
                entity(
                    updatedAtEpochMillis = OLDER,
                    isPendingSync = true,
                ),
            )

            // Then
            assertEquals(
                true,
                dao.rows.value
                    .single()
                    .isPendingSync,
            )
        }

    @Test
    fun `GIVEN no local row WHEN a remote progress arrives THEN it is inserted as synced`() = runTest {
        // Given
        prepareScenario(rows = emptyList())

        // When
        store.applyRemote(
            remote(
                positionSeconds = 300.0,
                isFinished = true,
            ),
        )

        // Then
        assertEquals(
            listOf(
                EpisodeProgressEntity(
                    book = "genesis",
                    episode = 1,
                    language = "pt-BR",
                    positionSeconds = 300.0,
                    isFinished = true,
                    updatedAtEpochMillis = NEWER,
                    finishedAtEpochMillis = NEWER,
                    unfinishedAtEpochMillis = null,
                    isPendingSync = false,
                ),
            ),
            dao.rows.value,
        )
    }

    @Test
    fun `GIVEN an older synced row WHEN a newer remote progress arrives THEN the remote overwrites it`() = runTest {
        // Given
        prepareScenario(
            rows = listOf(
                entity(
                    updatedAtEpochMillis = OLDER,
                    isPendingSync = false,
                ),
            ),
        )

        // When
        store.applyRemote(
            remote(
                positionSeconds = 300.0,
                isFinished = true,
            ),
        )

        // Then
        val row = dao.rows.value.single()
        assertEquals(300.0, row.positionSeconds)
        assertEquals(true, row.isFinished)
        assertEquals(NEWER, row.updatedAtEpochMillis)
        assertEquals(false, row.isPendingSync)
    }

    @Test
    fun `GIVEN a pending local row WHEN a newer remote progress arrives THEN the local position survives`() = runTest {
        // Given
        val local = entity(
            updatedAtEpochMillis = OLDER,
            isPendingSync = true,
        )
        prepareScenario(rows = listOf(local))

        // When
        store.applyRemote(
            remote(
                positionSeconds = 300.0,
                isFinished = false,
            ),
        )

        // Then
        assertEquals(listOf(local), dao.rows.value)
    }

    @Test
    fun `GIVEN a pending row WHEN a finished remote progress arrives THEN it stays pending and turns finished`() =
        runTest {
            // Given
            val local = entity(
                updatedAtEpochMillis = OLDER,
                isPendingSync = true,
            )
            prepareScenario(rows = listOf(local))

            // When
            store.applyRemote(
                remote(
                    positionSeconds = 300.0,
                    isFinished = true,
                ),
            )

            // Then
            assertEquals(
                listOf(
                    local.copy(
                        isFinished = true,
                        finishedAtEpochMillis = NEWER,
                    ),
                ),
                dao.rows.value,
            )
        }

    @Test
    fun `GIVEN a finished synced row WHEN a newer unfinished remote progress arrives THEN it stays finished`() =
        runTest {
            // Given
            val local = entity(
                updatedAtEpochMillis = OLDER,
                isPendingSync = false,
            ).copy(
                isFinished = true,
                finishedAtEpochMillis = OLDER,
            )
            prepareScenario(rows = listOf(local))

            // When
            store.applyRemote(
                remote(
                    positionSeconds = 30.0,
                    isFinished = false,
                ),
            )

            // Then
            val row = dao.rows.value.single()
            assertEquals(true, row.isFinished)
            assertEquals(30.0, row.positionSeconds)
        }

    @Test
    fun `GIVEN a synced row as new as the remote WHEN the remote progress arrives THEN the local row is kept`() =
        runTest {
            // Given
            val local = entity(
                updatedAtEpochMillis = NEWER,
                isPendingSync = false,
            )
            prepareScenario(rows = listOf(local))

            // When
            store.applyRemote(
                remote(
                    positionSeconds = 300.0,
                    isFinished = false,
                ),
            )

            // Then
            assertEquals(listOf(local), dao.rows.value)
        }

    @Test
    fun `GIVEN a finished synced row WHEN a newer remote not listened arrives THEN it is unfinished`() = runTest {
        // Given
        prepareScenario(
            rows = listOf(
                finished(
                    finishedAtEpochMillis = OLDER,
                    isPendingSync = false,
                ),
            ),
        )

        // When
        store.applyRemote(
            remote(
                positionSeconds = 0.0,
                isFinished = false,
            ).copy(
                finishedAt = OLDER_ISO,
                unfinishedAt = NEWER_ISO,
            ),
        )

        // Then
        val row = dao.rows.value.single()
        assertEquals(false, row.isFinished)
        assertEquals(NEWER, row.unfinishedAtEpochMillis)
        assertEquals(0.0, row.positionSeconds)
    }

    @Test
    fun `GIVEN a pending row finished earlier WHEN a newer remote not listened arrives THEN it is unfinished`() =
        runTest {
            // Given
            prepareScenario(
                rows = listOf(
                    finished(
                        finishedAtEpochMillis = OLDER,
                        isPendingSync = true,
                    ),
                ),
            )

            // When
            store.applyRemote(
                remote(
                    positionSeconds = 0.0,
                    isFinished = false,
                ).copy(unfinishedAt = NEWER_ISO),
            )

            // Then
            val row = dao.rows.value.single()
            assertEquals(false, row.isFinished)
            assertEquals(NEWER, row.unfinishedAtEpochMillis)
            assertEquals(true, row.isPendingSync)
        }

    @Test
    fun `GIVEN a row marked not listened WHEN a stale remote finish arrives THEN it stays not finished`() = runTest {
        // Given
        prepareScenario(
            rows = listOf(
                entity(
                    updatedAtEpochMillis = OLDER,
                    isPendingSync = false,
                ).copy(unfinishedAtEpochMillis = OLDER),
            ),
        )

        // When
        store.applyRemote(
            remote(
                positionSeconds = 300.0,
                isFinished = true,
            ).copy(finishedAt = OLDEST_ISO),
        )

        // Then
        val row = dao.rows.value.single()
        assertEquals(false, row.isFinished)
        assertEquals(OLDEST, row.finishedAtEpochMillis)
        assertEquals(OLDER, row.unfinishedAtEpochMillis)
    }

    @Test
    fun `GIVEN no local row WHEN an older build finished remote arrives THEN it finished at its update time`() =
        runTest {
            // Given
            prepareScenario(rows = emptyList())

            // When
            store.applyRemote(
                remote(
                    positionSeconds = 300.0,
                    isFinished = true,
                ).copy(finishedAt = null),
            )

            // Then
            val row = dao.rows.value.single()
            assertEquals(true, row.isFinished)
            assertEquals(NEWER, row.finishedAtEpochMillis)
        }

    @Test
    fun `GIVEN no local row WHEN a remote marked not listened arrives THEN it is inserted with both stamps`() =
        runTest {
            // Given
            prepareScenario(rows = emptyList())

            // When
            store.applyRemote(
                remote(
                    positionSeconds = 0.0,
                    isFinished = false,
                ).copy(
                    finishedAt = OLDEST_ISO,
                    unfinishedAt = OLDER_ISO,
                ),
            )

            // Then
            val row = dao.rows.value.single()
            assertEquals(false, row.isFinished)
            assertEquals(OLDEST, row.finishedAtEpochMillis)
            assertEquals(OLDER, row.unfinishedAtEpochMillis)
        }

    @Test
    fun `GIVEN a local row WHEN mapping it for the server THEN carries the user id`() = runTest {
        // Given
        prepareScenario(rows = emptyList())
        val local = entity(
            updatedAtEpochMillis = NEWER,
            isPendingSync = true,
        )

        // When
        val dto = store.toDto(
            userId = "user-1",
            entity = local,
        )

        // Then
        assertEquals(
            EpisodeProgressDto(
                userId = "user-1",
                book = "genesis",
                episode = 1,
                language = "pt-BR",
                positionSeconds = 60.0,
                isFinished = false,
                updatedAt = NEWER_ISO,
                finishedAt = null,
                unfinishedAt = null,
            ),
            dto,
        )
    }

    @Test
    fun `GIVEN local progress WHEN clearing THEN nothing is left`() = runTest {
        // Given
        prepareScenario(
            rows = listOf(
                entity(
                    updatedAtEpochMillis = OLDER,
                    isPendingSync = true,
                ),
            ),
        )

        // When
        store.clearLocal()

        // Then
        assertTrue(dao.rows.value.isEmpty())
    }

    private fun entity(
        updatedAtEpochMillis: Long,
        isPendingSync: Boolean,
    ): EpisodeProgressEntity = EpisodeProgressEntity(
        book = "genesis",
        episode = 1,
        language = "pt-BR",
        positionSeconds = 60.0,
        isFinished = false,
        updatedAtEpochMillis = updatedAtEpochMillis,
        finishedAtEpochMillis = null,
        unfinishedAtEpochMillis = null,
        isPendingSync = isPendingSync,
    )

    private fun finished(
        finishedAtEpochMillis: Long,
        isPendingSync: Boolean,
    ): EpisodeProgressEntity = entity(
        updatedAtEpochMillis = finishedAtEpochMillis,
        isPendingSync = isPendingSync,
    ).copy(
        isFinished = true,
        finishedAtEpochMillis = finishedAtEpochMillis,
    )

    private fun remote(
        positionSeconds: Double,
        isFinished: Boolean,
    ): EpisodeProgressDto = EpisodeProgressDto(
        userId = "user-1",
        book = "genesis",
        episode = 1,
        language = "pt-BR",
        positionSeconds = positionSeconds,
        isFinished = isFinished,
        updatedAt = NEWER_ISO,
        finishedAt = NEWER_ISO.takeIf { isFinished },
        unfinishedAt = null,
    )

    private fun prepareScenario(rows: List<EpisodeProgressEntity>) {
        dao = FakeEpisodeProgressDao(rows)
        store = EpisodeProgressLocalStore(
            episodeProgressDao = dao,
            mapper = EpisodeProgressMapper(EpisodeLanguageMapper()),
        )
    }

    private companion object {
        // Why: 2026-12-07T10:00:00Z and one and two seconds before it.
        const val NEWER = 1_796_637_600_000L
        const val OLDER = NEWER - 1_000L
        const val OLDEST = NEWER - 2_000L
        const val NEWER_ISO = "2026-12-07T10:00:00Z"
        const val OLDER_ISO = "2026-12-07T09:59:59Z"
        const val OLDEST_ISO = "2026-12-07T09:59:58Z"
    }
}
