package com.quare.bibleplanner.core.episodes.data.repository

import com.quare.bibleplanner.core.episodes.data.mapper.BookSlugMapper
import com.quare.bibleplanner.core.episodes.data.mapper.EpisodeLanguageMapper
import com.quare.bibleplanner.core.episodes.data.mapper.EpisodeProgressMapper
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeProgressModel
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.provider.room.entity.EpisodeProgressEntity
import com.quare.bibleplanner.core.provider.room.testing.FakeEpisodeProgressDao
import com.quare.bibleplanner.core.utils.locale.Language
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

internal class EpisodeProgressRepositoryImplTest {
    private lateinit var repository: EpisodeProgressRepositoryImpl
    private lateinit var dao: FakeEpisodeProgressDao

    @Test
    fun `GIVEN no saved progress WHEN saving THEN stores a pending row keyed by book slug episode and language tag`() =
        runTest {
            // Given
            prepareScenario(rows = emptyList())

            // When
            repository.saveProgress(
                bookId = BookId.FIRST_SA,
                episode = 3,
                language = Language.PORTUGUESE_BRAZIL,
                positionSeconds = 120.5,
                isFinished = false,
            )

            // Then
            assertEquals(
                listOf(
                    EpisodeProgressEntity(
                        book = "1-samuel",
                        episode = 3,
                        language = "pt-BR",
                        positionSeconds = 120.5,
                        isFinished = false,
                        updatedAtEpochMillis = NOW,
                        finishedAtEpochMillis = null,
                        unfinishedAtEpochMillis = null,
                        isPendingSync = true,
                    ),
                ),
                dao.rows.value,
            )
        }

    @Test
    fun `GIVEN a synced progress WHEN saving a new position THEN overwrites it and marks it pending`() = runTest {
        // Given
        prepareScenario(
            rows = listOf(
                row(
                    positionSeconds = 30.0,
                    isFinished = false,
                ),
            ),
        )

        // When
        repository.saveProgress(
            bookId = BookId.GEN,
            episode = 1,
            language = Language.ENGLISH,
            positionSeconds = 90.0,
            isFinished = false,
        )

        // Then
        assertEquals(
            listOf(
                EpisodeProgressEntity(
                    book = "genesis",
                    episode = 1,
                    language = "en",
                    positionSeconds = 90.0,
                    isFinished = false,
                    updatedAtEpochMillis = NOW,
                    finishedAtEpochMillis = null,
                    unfinishedAtEpochMillis = null,
                    isPendingSync = true,
                ),
            ),
            dao.rows.value,
        )
    }

    @Test
    fun `GIVEN a finished episode WHEN saving it again unfinished THEN it stays finished`() = runTest {
        // Given
        prepareScenario(
            rows = listOf(
                row(
                    positionSeconds = 800.0,
                    isFinished = true,
                ),
            ),
        )

        // When
        repository.saveProgress(
            bookId = BookId.GEN,
            episode = 1,
            language = Language.ENGLISH,
            positionSeconds = 5.0,
            isFinished = false,
        )

        // Then
        val saved = dao.rows.value.single()
        assertEquals(true, saved.isFinished)
        assertEquals(5.0, saved.positionSeconds)
    }

    @Test
    fun `GIVEN an unfinished episode WHEN saving it finished THEN it becomes finished`() = runTest {
        // Given
        prepareScenario(
            rows = listOf(
                row(
                    positionSeconds = 30.0,
                    isFinished = false,
                ),
            ),
        )

        // When
        repository.saveProgress(
            bookId = BookId.GEN,
            episode = 1,
            language = Language.ENGLISH,
            positionSeconds = 800.0,
            isFinished = true,
        )

        // Then
        assertEquals(
            true,
            dao.rows.value
                .single()
                .isFinished,
        )
    }

    @Test
    fun `GIVEN a finished episode in another language WHEN saving this one unfinished THEN it is unfinished`() =
        runTest {
            // Given
            prepareScenario(
                rows = listOf(
                    row(
                        positionSeconds = 800.0,
                        isFinished = true,
                    ),
                ),
            )

            // When
            repository.saveProgress(
                bookId = BookId.GEN,
                episode = 1,
                language = Language.SPANISH,
                positionSeconds = 5.0,
                isFinished = false,
            )

            // Then
            assertEquals(
                false,
                dao.rows.value
                    .single { row -> row.language == "es" }
                    .isFinished,
            )
        }

    @Test
    fun `GIVEN progress of several books WHEN observing a book THEN maps its rows and drops unknown languages`() =
        runTest {
            // Given
            prepareScenario(
                rows = listOf(
                    row(
                        positionSeconds = 30.0,
                        isFinished = false,
                    ),
                    row(
                        positionSeconds = 60.0,
                        isFinished = true,
                    ).copy(language = "pt-BR"),
                    row(
                        positionSeconds = 10.0,
                        isFinished = false,
                    ).copy(language = "fr"),
                    row(
                        positionSeconds = 20.0,
                        isFinished = false,
                    ).copy(book = "exodus"),
                ),
            )

            // When
            val progress = repository.observeBookProgress(BookId.GEN).first()

            // Then
            assertEquals(
                listOf(
                    EpisodeProgressModel(
                        episode = 1,
                        language = Language.ENGLISH,
                        positionSeconds = 30.0,
                        isFinished = false,
                        updatedAtEpochMillis = 1_000L,
                    ),
                    EpisodeProgressModel(
                        episode = 1,
                        language = Language.PORTUGUESE_BRAZIL,
                        positionSeconds = 60.0,
                        isFinished = true,
                        updatedAtEpochMillis = 1_000L,
                    ),
                ),
                progress,
            )
        }

    @Test
    fun `GIVEN no saved progress WHEN saving it finished THEN stamps it finished now and never unfinished`() = runTest {
        // Given
        prepareScenario(rows = emptyList())

        // When
        repository.saveProgress(
            bookId = BookId.GEN,
            episode = 1,
            language = Language.ENGLISH,
            positionSeconds = 800.0,
            isFinished = true,
        )

        // Then
        val saved = dao.rows.value.single()
        assertEquals(true, saved.isFinished)
        assertEquals(NOW, saved.finishedAtEpochMillis)
        assertNull(saved.unfinishedAtEpochMillis)
    }

    @Test
    fun `GIVEN an episode marked not listened WHEN saving progress unfinished THEN it stays not listened`() = runTest {
        // Given
        prepareScenario(
            rows = listOf(
                row(
                    positionSeconds = 0.0,
                    isFinished = false,
                ).copy(
                    finishedAtEpochMillis = 500L,
                    unfinishedAtEpochMillis = 1_000L,
                ),
            ),
        )

        // When
        repository.saveProgress(
            bookId = BookId.GEN,
            episode = 1,
            language = Language.ENGLISH,
            positionSeconds = 40.0,
            isFinished = false,
        )

        // Then
        val saved = dao.rows.value.single()
        assertEquals(false, saved.isFinished)
        assertEquals(500L, saved.finishedAtEpochMillis)
        assertEquals(1_000L, saved.unfinishedAtEpochMillis)
        assertEquals(40.0, saved.positionSeconds)
    }

    @Test
    fun `GIVEN an episode marked not listened WHEN hearing it to the end again THEN it is finished again`() = runTest {
        // Given
        prepareScenario(
            rows = listOf(
                row(
                    positionSeconds = 0.0,
                    isFinished = false,
                ).copy(
                    finishedAtEpochMillis = 500L,
                    unfinishedAtEpochMillis = 1_000L,
                ),
            ),
        )

        // When
        repository.saveProgress(
            bookId = BookId.GEN,
            episode = 1,
            language = Language.ENGLISH,
            positionSeconds = 800.0,
            isFinished = true,
        )

        // Then
        val saved = dao.rows.value.single()
        assertEquals(true, saved.isFinished)
        assertEquals(NOW, saved.finishedAtEpochMillis)
        assertEquals(1_000L, saved.unfinishedAtEpochMillis)
    }

    @Test
    fun `GIVEN a partly heard episode WHEN marking it listened THEN it is finished now keeping its position`() =
        runTest {
            // Given
            prepareScenario(
                rows = listOf(
                    row(
                        positionSeconds = 120.0,
                        isFinished = false,
                    ),
                ),
            )

            // When
            repository.markListened(
                bookId = BookId.GEN,
                episode = 1,
                language = Language.ENGLISH,
            )

            // Then
            assertEquals(
                listOf(
                    EpisodeProgressEntity(
                        book = "genesis",
                        episode = 1,
                        language = "en",
                        positionSeconds = 120.0,
                        isFinished = true,
                        updatedAtEpochMillis = NOW,
                        finishedAtEpochMillis = NOW,
                        unfinishedAtEpochMillis = null,
                        isPendingSync = true,
                    ),
                ),
                dao.rows.value,
            )
        }

    @Test
    fun `GIVEN no saved progress WHEN marking an episode listened THEN stores it finished from the start`() = runTest {
        // Given
        prepareScenario(rows = emptyList())

        // When
        repository.markListened(
            bookId = BookId.FIRST_SA,
            episode = 3,
            language = Language.PORTUGUESE_BRAZIL,
        )

        // Then
        assertEquals(
            listOf(
                EpisodeProgressEntity(
                    book = "1-samuel",
                    episode = 3,
                    language = "pt-BR",
                    positionSeconds = 0.0,
                    isFinished = true,
                    updatedAtEpochMillis = NOW,
                    finishedAtEpochMillis = NOW,
                    unfinishedAtEpochMillis = null,
                    isPendingSync = true,
                ),
            ),
            dao.rows.value,
        )
    }

    @Test
    fun `GIVEN progress in two languages WHEN marking one language listened THEN the other stays as it was`() =
        runTest {
            // Given
            val spanish = row(
                positionSeconds = 30.0,
                isFinished = false,
            ).copy(language = "es")
            prepareScenario(
                rows = listOf(
                    row(
                        positionSeconds = 60.0,
                        isFinished = false,
                    ),
                    spanish,
                ),
            )

            // When
            repository.markListened(
                bookId = BookId.GEN,
                episode = 1,
                language = Language.ENGLISH,
            )

            // Then
            assertEquals(spanish, dao.rows.value.single { row -> row.language == "es" })
            assertEquals(
                true,
                dao.rows.value
                    .single { row -> row.language == "en" }
                    .isFinished,
            )
        }

    @Test
    fun `GIVEN an episode marked not listened earlier WHEN marking it listened THEN it is finished again`() = runTest {
        // Given
        prepareScenario(
            rows = listOf(
                row(
                    positionSeconds = 0.0,
                    isFinished = false,
                ).copy(
                    finishedAtEpochMillis = 500L,
                    unfinishedAtEpochMillis = 1_000L,
                ),
            ),
        )

        // When
        repository.markListened(
            bookId = BookId.GEN,
            episode = 1,
            language = Language.ENGLISH,
        )

        // Then
        val saved = dao.rows.value.single()
        assertEquals(true, saved.isFinished)
        assertEquals(NOW, saved.finishedAtEpochMillis)
    }

    @Test
    fun `GIVEN an episode finished in two languages WHEN marking it not listened THEN unfinishes all in place`() =
        runTest {
            // Given
            prepareScenario(
                rows = listOf(
                    row(
                        positionSeconds = 800.0,
                        isFinished = true,
                    ),
                    row(
                        positionSeconds = 700.0,
                        isFinished = true,
                    ).copy(language = "pt-BR"),
                ),
            )

            // When
            repository.markNotListened(
                bookId = BookId.GEN,
                episode = 1,
            )

            // Then
            assertEquals(
                listOf(
                    "en" to 800.0,
                    "pt-BR" to 700.0,
                ).map { (language, positionSeconds) ->
                    EpisodeProgressEntity(
                        book = "genesis",
                        episode = 1,
                        language = language,
                        positionSeconds = positionSeconds,
                        isFinished = false,
                        updatedAtEpochMillis = NOW,
                        finishedAtEpochMillis = 1_000L,
                        unfinishedAtEpochMillis = NOW,
                        isPendingSync = true,
                    )
                },
                dao.rows.value.sortedBy(EpisodeProgressEntity::language),
            )
        }

    @Test
    fun `GIVEN other episodes and books WHEN marking one episode not listened THEN they stay as they were`() = runTest {
        // Given
        val otherEpisode = row(
            positionSeconds = 800.0,
            isFinished = true,
        ).copy(episode = 2)
        val otherBook = row(
            positionSeconds = 800.0,
            isFinished = true,
        ).copy(book = "exodus")
        prepareScenario(
            rows = listOf(
                row(
                    positionSeconds = 800.0,
                    isFinished = true,
                ),
                otherEpisode,
                otherBook,
            ),
        )

        // When
        repository.markNotListened(
            bookId = BookId.GEN,
            episode = 1,
        )

        // Then
        assertEquals(
            listOf(otherEpisode, otherBook),
            dao.rows.value.filterNot { row -> row.book == "genesis" && row.episode == 1 },
        )
    }

    @Test
    fun `GIVEN no saved progress WHEN marking an episode not listened THEN nothing is stored`() = runTest {
        // Given
        prepareScenario(rows = emptyList())

        // When
        repository.markNotListened(
            bookId = BookId.GEN,
            episode = 1,
        )

        // Then
        assertTrue(dao.rows.value.isEmpty())
    }

    private fun row(
        positionSeconds: Double,
        isFinished: Boolean,
    ): EpisodeProgressEntity = EpisodeProgressEntity(
        book = "genesis",
        episode = 1,
        language = "en",
        positionSeconds = positionSeconds,
        isFinished = isFinished,
        updatedAtEpochMillis = 1_000L,
        finishedAtEpochMillis = 1_000L.takeIf { isFinished },
        unfinishedAtEpochMillis = null,
        isPendingSync = false,
    )

    private fun prepareScenario(rows: List<EpisodeProgressEntity>) {
        dao = FakeEpisodeProgressDao(rows)
        val languageMapper = EpisodeLanguageMapper()
        repository = EpisodeProgressRepositoryImpl(
            episodeProgressDao = dao,
            currentTimestampProvider = { NOW },
            bookSlugMapper = BookSlugMapper(),
            languageMapper = languageMapper,
            progressMapper = EpisodeProgressMapper(languageMapper),
        )
    }

    private companion object {
        const val NOW = 5_000L
    }
}
