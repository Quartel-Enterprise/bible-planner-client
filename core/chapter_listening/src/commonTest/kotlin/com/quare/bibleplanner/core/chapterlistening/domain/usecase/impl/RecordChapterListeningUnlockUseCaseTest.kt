package com.quare.bibleplanner.core.chapterlistening.domain.usecase.impl

import com.quare.bibleplanner.core.chapterlistening.domain.model.ListeningDayStatusModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.ListeningUnlockModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.ListeningUnlockSource
import com.quare.bibleplanner.core.chapterlistening.domain.repository.ChapterListeningUnlockRepository
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.model.book.ChapterLocationModel
import kotlinx.coroutines.test.runTest
import kotlinx.io.IOException
import kotlin.coroutines.cancellation.CancellationException
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

internal class RecordChapterListeningUnlockUseCaseTest {
    private val genesisOne = ChapterLocationModel(
        bookId = BookId.GEN,
        chapterNumber = 1,
    )
    private lateinit var useCase: RecordChapterListeningUnlockUseCase
    private lateinit var unlockRepository: RecordingUnlockRepository

    @Test
    fun `GIVEN a chapter WHEN recording its unlock THEN stores it with the way it was earned`() = runTest {
        // Given
        prepareScenario(writeError = null)

        // When
        useCase(
            chapter = genesisOne,
            source = ListeningUnlockSource.REWARDED,
        )

        // Then
        assertEquals(listOf(genesisOne to ListeningUnlockSource.REWARDED), unlockRepository.additions)
    }

    @Test
    fun `GIVEN a full disk WHEN recording an unlock THEN does not fail for the caller`() = runTest {
        // Given
        prepareScenario(writeError = IOException("No space left on device"))

        // When
        val result = runCatching {
            useCase(
                chapter = genesisOne,
                source = ListeningUnlockSource.REWARDED,
            )
        }

        // Then
        assertTrue(result.isSuccess)
        assertEquals(listOf(genesisOne to ListeningUnlockSource.REWARDED), unlockRepository.additions)
    }

    @Test
    fun `GIVEN the caller was cancelled WHEN recording an unlock THEN lets the cancellation through`() = runTest {
        // Given
        prepareScenario(writeError = CancellationException("cancelled"))

        // When
        val result = runCatching {
            useCase(
                chapter = genesisOne,
                source = ListeningUnlockSource.REWARDED,
            )
        }

        // Then
        assertIs<CancellationException>(result.exceptionOrNull())
    }

    private fun prepareScenario(writeError: Exception?) {
        unlockRepository = RecordingUnlockRepository(writeError)
        useCase = RecordChapterListeningUnlockUseCase(unlockRepository)
    }
}

private class RecordingUnlockRepository(
    private val writeError: Exception?,
) : ChapterListeningUnlockRepository {
    val additions = mutableListOf<Pair<ChapterLocationModel, ListeningUnlockSource>>()

    override suspend fun loadTodayUnlocks(): List<ListeningUnlockModel> = error("unused")

    override suspend fun loadIsUnlimitedToday(): Boolean = error("unused")

    override suspend fun addUnlock(
        chapter: ChapterLocationModel,
        source: ListeningUnlockSource,
    ) {
        additions += chapter to source
        writeError?.let { throw it }
    }

    override suspend fun confirmUnlock(chapter: ChapterLocationModel) = error("unused")

    override suspend fun removeUnlock(chapter: ChapterLocationModel) = error("unused")

    override suspend fun markUnlockPlayed(chapter: ChapterLocationModel) = error("unused")

    override suspend fun giveBackFreeUnlock(chapter: ChapterLocationModel) = error("unused")

    override suspend fun reclaimUnlock(chapter: ChapterLocationModel) = error("unused")

    override suspend fun fetchAccountStatus(): ListeningDayStatusModel? = error("unused")
}
