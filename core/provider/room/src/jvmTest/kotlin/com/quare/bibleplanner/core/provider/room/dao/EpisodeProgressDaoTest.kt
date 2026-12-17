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
            assertEquals(
                local.copy(
                    isFinished = true,
                    finishedAtEpochMillis = NEWER,
                ),
                getRow(),
            )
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
                ).copy(finishedAtEpochMillis = OLDER),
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
                ).copy(finishedAtEpochMillis = OLDER),
                getRow(),
            )
        }

    @Test
    fun `GIVEN a row marked as not listened WHEN saving a later replay progress THEN stays not finished`() = runTest {
        // Given
        dao.upsertProgress(
            row(
                positionSeconds = 0.0,
                isFinished = false,
                updatedAt = NEWER,
                finishedAt = OLDER,
                unfinishedAt = NEWER,
                isPendingSync = false,
            ),
        )

        // When
        dao.saveLocalProgress(
            row(
                positionSeconds = 45.0,
                isFinished = false,
                updatedAt = NEWEST,
                finishedAt = null,
                unfinishedAt = null,
                isPendingSync = true,
            ),
        )

        // Then
        assertEquals(
            row(
                positionSeconds = 45.0,
                isFinished = false,
                updatedAt = NEWEST,
                finishedAt = OLDER,
                unfinishedAt = NEWER,
                isPendingSync = true,
            ),
            getRow(),
        )
    }

    @Test
    fun `GIVEN a row marked as not listened WHEN saving a newer finish THEN finishes it again`() = runTest {
        // Given
        dao.upsertProgress(
            row(
                positionSeconds = 0.0,
                isFinished = false,
                updatedAt = NEWER,
                finishedAt = OLDER,
                unfinishedAt = NEWER,
                isPendingSync = false,
            ),
        )

        // When
        dao.saveLocalProgress(
            row(
                positionSeconds = 600.0,
                isFinished = true,
                updatedAt = NEWEST,
                finishedAt = NEWEST,
                unfinishedAt = null,
                isPendingSync = true,
            ),
        )

        // Then
        assertEquals(
            row(
                positionSeconds = 600.0,
                isFinished = true,
                updatedAt = NEWEST,
                finishedAt = NEWEST,
                unfinishedAt = NEWER,
                isPendingSync = true,
            ),
            getRow(),
        )
    }

    @Test
    fun `GIVEN no row WHEN saving a finish THEN inserts it finished`() = runTest {
        // Given
        val finish = row(
            positionSeconds = 600.0,
            isFinished = true,
            updatedAt = NEWER,
            finishedAt = NEWER,
            unfinishedAt = null,
            isPendingSync = true,
        )

        // When
        dao.saveLocalProgress(finish)

        // Then
        assertEquals(finish, getRow())
    }

    @Test
    fun `GIVEN no row WHEN marking as listened THEN inserts a pending finished row at the start`() = runTest {
        // Given
        val finishedAt = NEWER

        // When
        dao.markLocalFinished(
            book = BOOK,
            episode = EPISODE,
            language = LANGUAGE,
            finishedAt = finishedAt,
        )

        // Then
        assertEquals(
            row(
                positionSeconds = 0.0,
                isFinished = true,
                updatedAt = NEWER,
                finishedAt = NEWER,
                unfinishedAt = null,
                isPendingSync = true,
            ),
            getRow(),
        )
    }

    @Test
    fun `GIVEN a synced row halfway WHEN marking as listened THEN keeps the position and finishes it as pending`() =
        runTest {
            // Given
            dao.upsertProgress(
                row(
                    positionSeconds = 120.0,
                    isFinished = false,
                    updatedAt = OLDER,
                    finishedAt = null,
                    unfinishedAt = null,
                    isPendingSync = false,
                ),
            )

            // When
            dao.markLocalFinished(
                book = BOOK,
                episode = EPISODE,
                language = LANGUAGE,
                finishedAt = NEWER,
            )

            // Then
            assertEquals(
                row(
                    positionSeconds = 120.0,
                    isFinished = true,
                    updatedAt = NEWER,
                    finishedAt = NEWER,
                    unfinishedAt = null,
                    isPendingSync = true,
                ),
                getRow(),
            )
        }

    @Test
    fun `GIVEN a row marked as not listened WHEN marking as listened later THEN finishes it again`() = runTest {
        // Given
        dao.upsertProgress(
            row(
                positionSeconds = 0.0,
                isFinished = false,
                updatedAt = NEWER,
                finishedAt = OLDER,
                unfinishedAt = NEWER,
                isPendingSync = false,
            ),
        )

        // When
        dao.markLocalFinished(
            book = BOOK,
            episode = EPISODE,
            language = LANGUAGE,
            finishedAt = NEWEST,
        )

        // Then
        assertEquals(
            row(
                positionSeconds = 0.0,
                isFinished = true,
                updatedAt = NEWEST,
                finishedAt = NEWEST,
                unfinishedAt = NEWER,
                isPendingSync = true,
            ),
            getRow(),
        )
    }

    @Test
    fun `GIVEN rows in two languages WHEN marking one as listened THEN leaves the other language untouched`() =
        runTest {
            // Given
            val otherLanguage = row(
                positionSeconds = 30.0,
                isFinished = false,
                updatedAt = OLDER,
                finishedAt = null,
                unfinishedAt = null,
                isPendingSync = false,
                language = OTHER_LANGUAGE,
            )
            dao.upsertProgress(otherLanguage)

            // When
            dao.markLocalFinished(
                book = BOOK,
                episode = EPISODE,
                language = LANGUAGE,
                finishedAt = NEWER,
            )

            // Then
            assertEquals(otherLanguage, getRow(language = OTHER_LANGUAGE))
        }

    @Test
    fun `GIVEN finished rows in two languages WHEN marking as not listened THEN unfinishes both in place`() = runTest {
        // Given
        listOf(
            LANGUAGE,
            OTHER_LANGUAGE,
        ).forEach { language ->
            dao.upsertProgress(
                row(
                    positionSeconds = 600.0,
                    isFinished = true,
                    updatedAt = OLDER,
                    finishedAt = OLDER,
                    unfinishedAt = null,
                    isPendingSync = false,
                    language = language,
                ),
            )
        }

        // When
        dao.markLocalUnfinished(
            book = BOOK,
            episode = EPISODE,
            unfinishedAt = NEWER,
        )

        // Then
        assertEquals(
            listOf(
                LANGUAGE,
                OTHER_LANGUAGE,
            ).map { language ->
                row(
                    positionSeconds = 600.0,
                    isFinished = false,
                    updatedAt = NEWER,
                    finishedAt = OLDER,
                    unfinishedAt = NEWER,
                    isPendingSync = true,
                    language = language,
                )
            }.toSet(),
            dao
                .getEpisodeProgress(
                    book = BOOK,
                    episode = EPISODE,
                ).toSet(),
        )
    }

    @Test
    fun `GIVEN a row heard partway in another language WHEN marking as not listened THEN keeps its update time`() =
        runTest {
            // Given
            dao.upsertProgress(
                row(
                    positionSeconds = 600.0,
                    isFinished = true,
                    updatedAt = OLDER,
                    finishedAt = OLDER,
                    unfinishedAt = null,
                    isPendingSync = false,
                    language = LANGUAGE,
                ),
            )
            dao.upsertProgress(
                row(
                    positionSeconds = 300.0,
                    isFinished = false,
                    updatedAt = OLDER,
                    finishedAt = null,
                    unfinishedAt = null,
                    isPendingSync = false,
                    language = OTHER_LANGUAGE,
                ),
            )

            // When
            dao.markLocalUnfinished(
                book = BOOK,
                episode = EPISODE,
                unfinishedAt = NEWER,
            )

            // Then
            assertEquals(NEWER, getRow(language = LANGUAGE)?.updatedAtEpochMillis)
            assertEquals(
                row(
                    positionSeconds = 300.0,
                    isFinished = false,
                    updatedAt = OLDER,
                    finishedAt = null,
                    unfinishedAt = NEWER,
                    isPendingSync = true,
                    language = OTHER_LANGUAGE,
                ),
                getRow(language = OTHER_LANGUAGE),
            )
        }

    @Test
    fun `GIVEN a finish stamped ahead of this clock WHEN marking as not listened THEN clears it`() = runTest {
        // Given
        dao.upsertProgress(
            row(
                positionSeconds = 600.0,
                isFinished = true,
                updatedAt = NEWER,
                finishedAt = NEWER,
                unfinishedAt = null,
                isPendingSync = false,
                language = LANGUAGE,
            ),
        )

        // When
        dao.markLocalUnfinished(
            book = BOOK,
            episode = EPISODE,
            unfinishedAt = OLDER,
        )

        // Then
        assertEquals(
            row(
                positionSeconds = 600.0,
                isFinished = false,
                updatedAt = NEWER + 1,
                finishedAt = NEWER,
                unfinishedAt = NEWER + 1,
                isPendingSync = true,
                language = LANGUAGE,
            ),
            getRow(),
        )
    }

    @Test
    fun `GIVEN an unmark stamped ahead of this clock WHEN marking or hearing it as listened THEN finishes it`() =
        runTest {
            // Given
            dao.upsertProgress(
                row(
                    positionSeconds = 0.0,
                    isFinished = false,
                    updatedAt = NEWER,
                    finishedAt = OLDER,
                    unfinishedAt = NEWER,
                    isPendingSync = false,
                    language = LANGUAGE,
                ),
            )

            // When
            dao.markLocalFinished(
                book = BOOK,
                episode = EPISODE,
                language = LANGUAGE,
                finishedAt = OLDER,
            )
            val marked = getRow()
            dao.markLocalUnfinished(
                book = BOOK,
                episode = EPISODE,
                unfinishedAt = OLDER,
            )
            dao.saveLocalProgress(
                row(
                    positionSeconds = 600.0,
                    isFinished = true,
                    updatedAt = OLDER,
                    finishedAt = OLDER,
                    unfinishedAt = null,
                    isPendingSync = true,
                    language = LANGUAGE,
                ),
            )

            // Then
            assertEquals(true, marked?.isFinished)
            assertEquals(NEWER + 1, marked?.finishedAtEpochMillis)
            assertEquals(true, getRow()?.isFinished)
        }

    @Test
    fun `GIVEN a row stamped ahead of the clock WHEN saving a position THEN stamps it after the row`() = runTest {
        // Given
        dao.upsertProgress(
            row(
                positionSeconds = 0.0,
                isFinished = false,
                updatedAt = NEWER,
                finishedAt = OLDER,
                unfinishedAt = NEWER,
                isPendingSync = false,
            ),
        )

        // When
        dao.saveLocalProgress(
            row(
                positionSeconds = 45.0,
                isFinished = false,
                updatedAt = OLDER,
                finishedAt = null,
                unfinishedAt = null,
                isPendingSync = true,
            ),
        )

        // Then
        assertEquals(
            row(
                positionSeconds = 45.0,
                isFinished = false,
                updatedAt = NEWER + 1,
                finishedAt = OLDER,
                unfinishedAt = NEWER,
                isPendingSync = true,
            ),
            getRow(),
        )
    }

    @Test
    fun `GIVEN finished rows of other episodes WHEN marking one as not listened THEN leaves them untouched`() =
        runTest {
            // Given
            val otherEpisode = row(
                positionSeconds = 600.0,
                isFinished = true,
                updatedAt = OLDER,
                finishedAt = OLDER,
                unfinishedAt = null,
                isPendingSync = false,
                episode = OTHER_EPISODE,
            )
            val otherBook = otherEpisode.copy(
                book = OTHER_BOOK,
                episode = EPISODE,
            )
            dao.upsertProgress(otherEpisode)
            dao.upsertProgress(otherBook)

            // When
            dao.markLocalUnfinished(
                book = BOOK,
                episode = EPISODE,
                unfinishedAt = NEWER,
            )

            // Then
            assertEquals(otherEpisode, getRow(episode = OTHER_EPISODE))
            assertEquals(otherBook, getRow(book = OTHER_BOOK))
        }

    @Test
    fun `GIVEN no row WHEN marking as not listened THEN creates nothing`() = runTest {
        // Given
        val unfinishedAt = NEWER

        // When
        dao.markLocalUnfinished(
            book = BOOK,
            episode = EPISODE,
            unfinishedAt = unfinishedAt,
        )

        // Then
        assertEquals(
            emptyList(),
            dao.getEpisodeProgress(
                book = BOOK,
                episode = EPISODE,
            ),
        )
    }

    @Test
    fun `GIVEN a finished synced row WHEN a newer remote not listened arrives THEN clears the finish`() = runTest {
        // Given
        dao.upsertProgress(
            row(
                positionSeconds = 600.0,
                isFinished = true,
                updatedAt = OLDER,
                finishedAt = OLDER,
                unfinishedAt = null,
                isPendingSync = false,
            ),
        )

        // When
        dao.applyRemoteProgress(
            row(
                positionSeconds = 0.0,
                isFinished = false,
                updatedAt = NEWER,
                finishedAt = OLDER,
                unfinishedAt = NEWER,
                isPendingSync = false,
            ),
        )

        // Then
        assertEquals(
            row(
                positionSeconds = 0.0,
                isFinished = false,
                updatedAt = NEWER,
                finishedAt = OLDER,
                unfinishedAt = NEWER,
                isPendingSync = false,
            ),
            getRow(),
        )
    }

    @Test
    fun `GIVEN a pending row marked as not listened WHEN a stale remote finish arrives THEN stays not finished`() =
        runTest {
            // Given
            val local = row(
                positionSeconds = 0.0,
                isFinished = false,
                updatedAt = NEWER,
                finishedAt = OLDER,
                unfinishedAt = NEWER,
                isPendingSync = true,
            )
            dao.upsertProgress(local)

            // When
            dao.applyRemoteProgress(
                row(
                    positionSeconds = 600.0,
                    isFinished = true,
                    updatedAt = NEWEST,
                    finishedAt = MIDDLE,
                    unfinishedAt = null,
                    isPendingSync = false,
                ),
            )

            // Then
            assertEquals(local.copy(finishedAtEpochMillis = MIDDLE), getRow())
        }

    @Test
    fun `GIVEN a row marked as not listened WHEN a remote finish newer than it arrives THEN finishes it`() = runTest {
        // Given
        dao.upsertProgress(
            row(
                positionSeconds = 0.0,
                isFinished = false,
                updatedAt = NEWER,
                finishedAt = OLDER,
                unfinishedAt = NEWER,
                isPendingSync = true,
            ),
        )

        // When
        dao.applyRemoteProgress(
            row(
                positionSeconds = 600.0,
                isFinished = true,
                updatedAt = NEWEST,
                finishedAt = NEWEST,
                unfinishedAt = NEWER,
                isPendingSync = false,
            ),
        )

        // Then
        assertEquals(
            row(
                positionSeconds = 0.0,
                isFinished = true,
                updatedAt = NEWER,
                finishedAt = NEWEST,
                unfinishedAt = NEWER,
                isPendingSync = true,
            ),
            getRow(),
        )
    }

    @Test
    fun `GIVEN a synced row with stamps WHEN a newer remote row without stamps arrives THEN keeps the stamps`() =
        runTest {
            // Given
            dao.upsertProgress(
                row(
                    positionSeconds = 0.0,
                    isFinished = false,
                    updatedAt = OLDER,
                    finishedAt = OLDER,
                    unfinishedAt = OLDER,
                    isPendingSync = false,
                ),
            )

            // When
            dao.applyRemoteProgress(
                row(
                    positionSeconds = 90.0,
                    isFinished = false,
                    updatedAt = NEWER,
                    finishedAt = null,
                    unfinishedAt = null,
                    isPendingSync = false,
                ),
            )

            // Then
            assertEquals(
                row(
                    positionSeconds = 90.0,
                    isFinished = false,
                    updatedAt = NEWER,
                    finishedAt = OLDER,
                    unfinishedAt = OLDER,
                    isPendingSync = false,
                ),
                getRow(),
            )
        }

    @Test
    fun `GIVEN a newer synced row WHEN an older remote finish arrives THEN keeps the position and finishes it`() =
        runTest {
            // Given
            val local = row(
                positionSeconds = 30.0,
                isFinished = false,
                updatedAt = NEWER,
                finishedAt = null,
                unfinishedAt = null,
                isPendingSync = false,
            )
            dao.upsertProgress(local)

            // When
            dao.applyRemoteProgress(
                row(
                    positionSeconds = 600.0,
                    isFinished = true,
                    updatedAt = OLDER,
                    finishedAt = OLDER,
                    unfinishedAt = null,
                    isPendingSync = false,
                ),
            )

            // Then
            assertEquals(
                local.copy(
                    isFinished = true,
                    finishedAtEpochMillis = OLDER,
                ),
                getRow(),
            )
        }

    @Test
    fun `GIVEN rows of several languages episodes and books WHEN reading an episode THEN returns only its languages`() =
        runTest {
            // Given
            val rows = listOf(
                row(
                    positionSeconds = 10.0,
                    isFinished = false,
                    updatedAt = OLDER,
                    finishedAt = null,
                    unfinishedAt = null,
                    isPendingSync = false,
                ),
                row(
                    positionSeconds = 20.0,
                    isFinished = false,
                    updatedAt = OLDER,
                    finishedAt = null,
                    unfinishedAt = null,
                    isPendingSync = false,
                    language = OTHER_LANGUAGE,
                ),
            )
            (
                rows +
                    rows.first().copy(episode = OTHER_EPISODE) +
                    rows.first().copy(book = OTHER_BOOK)
            ).forEach { dao.upsertProgress(it) }

            // When
            val episodeRows = dao.getEpisodeProgress(
                book = BOOK,
                episode = EPISODE,
            )

            // Then
            assertEquals(rows.toSet(), episodeRows.toSet())
        }

    private suspend fun getRow(
        book: String = BOOK,
        episode: Int = EPISODE,
        language: String = LANGUAGE,
    ): EpisodeProgressEntity? = dao.getProgress(
        book = book,
        episode = episode,
        language = language,
    )

    private fun row(
        positionSeconds: Double,
        isFinished: Boolean,
        updatedAt: Long,
        finishedAt: Long?,
        unfinishedAt: Long?,
        isPendingSync: Boolean,
        book: String = BOOK,
        episode: Int = EPISODE,
        language: String = LANGUAGE,
    ): EpisodeProgressEntity = EpisodeProgressEntity(
        book = book,
        episode = episode,
        language = language,
        positionSeconds = positionSeconds,
        isFinished = isFinished,
        updatedAtEpochMillis = updatedAt,
        finishedAtEpochMillis = finishedAt,
        unfinishedAtEpochMillis = unfinishedAt,
        isPendingSync = isPendingSync,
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
        finishedAtEpochMillis = updatedAt.takeIf { isFinished },
        unfinishedAtEpochMillis = null,
        isPendingSync = isPendingSync,
    )

    private companion object {
        const val BOOK = "genesis"
        const val EPISODE = 1
        const val LANGUAGE = "pt-BR"
        const val OTHER_BOOK = "exodus"
        const val OTHER_EPISODE = 2
        const val OTHER_LANGUAGE = "en"
        const val OLDER = 1_000L
        const val MIDDLE = 1_500L
        const val NEWER = 2_000L
        const val NEWEST = 3_000L
    }
}
