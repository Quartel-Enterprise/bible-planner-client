package com.quare.bibleplanner.core.chapterlistening.domain.usecase.impl

import com.quare.bibleplanner.core.chapterlistening.domain.repository.ChapterListeningUnlockRepository
import com.quare.bibleplanner.core.chapterlistening.domain.usecase.ListeningDateProvider
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.model.book.ChapterLocationModel
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.io.IOException
import kotlin.coroutines.cancellation.CancellationException
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

internal class RecordChapterListeningUnlockUseCaseTest {
    private val today = LocalDate(
        year = 2026,
        month = 10,
        day = 4,
    )
    private val genesisOne = ChapterLocationModel(
        bookId = BookId.GEN,
        chapterNumber = 1,
    )
    private lateinit var useCase: RecordChapterListeningUnlockUseCase
    private lateinit var unlockRepository: RecordingUnlockRepository

    @Test
    fun `GIVEN a chapter WHEN recording its unlock THEN stores it for today`() = runTest {
        // Given
        prepareScenario(writeError = null)

        // When
        useCase(genesisOne)

        // Then
        assertEquals(listOf(today to genesisOne), unlockRepository.additions)
    }

    @Test
    fun `GIVEN a full disk WHEN recording an unlock THEN does not fail for the caller`() = runTest {
        // Given
        prepareScenario(writeError = IOException("No space left on device"))

        // When
        val result = runCatching { useCase(genesisOne) }

        // Then
        assertTrue(result.isSuccess)
        assertEquals(listOf(today to genesisOne), unlockRepository.additions)
    }

    @Test
    fun `GIVEN the caller was cancelled WHEN recording an unlock THEN lets the cancellation through`() = runTest {
        // Given
        prepareScenario(writeError = CancellationException("cancelled"))

        // When
        val result = runCatching { useCase(genesisOne) }

        // Then
        assertIs<CancellationException>(result.exceptionOrNull())
    }

    private fun prepareScenario(writeError: Exception?) {
        unlockRepository = RecordingUnlockRepository(writeError)
        useCase = RecordChapterListeningUnlockUseCase(
            unlockRepository = unlockRepository,
            dateProvider = ListeningDateProvider(
                currentTimestampProvider = { 0L },
                localDateTimeProvider = { LocalDateTime(today, LocalTime(9, 0)) },
            ),
        )
    }
}

private class RecordingUnlockRepository(
    private val writeError: Exception?,
) : ChapterListeningUnlockRepository {
    val additions = mutableListOf<Pair<LocalDate, ChapterLocationModel>>()

    override suspend fun getUnlockedChapters(date: LocalDate): Set<ChapterLocationModel> = error("unused")

    override suspend fun addUnlockedChapter(
        date: LocalDate,
        chapter: ChapterLocationModel,
    ) {
        additions += date to chapter
        writeError?.let { throw it }
    }
}
