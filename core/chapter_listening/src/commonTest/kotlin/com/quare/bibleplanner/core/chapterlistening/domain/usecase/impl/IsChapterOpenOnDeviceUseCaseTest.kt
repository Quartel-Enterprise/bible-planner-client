package com.quare.bibleplanner.core.chapterlistening.domain.usecase.impl

import com.quare.bibleplanner.core.chapterlistening.domain.model.ListeningUnlockSource
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.model.book.ChapterLocationModel
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

internal class IsChapterOpenOnDeviceUseCaseTest {
    private val genesisOne = ChapterLocationModel(
        bookId = BookId.GEN,
        chapterNumber = 1,
    )
    private lateinit var useCase: IsChapterOpenOnDeviceUseCase
    private lateinit var unlockRepository: FakeChapterListeningUnlockRepository

    @Test
    fun `GIVEN a Pro user WHEN checking a chapter THEN it is open`() = runTest {
        // Given
        prepareScenario(isPro = true)

        // When
        val isOpen = useCase(genesisOne)

        // Then
        assertTrue(isOpen)
    }

    @Test
    fun `GIVEN a chapter unlocked here WHEN checking it THEN it is open`() = runTest {
        // Given
        prepareScenario()
        unlockRepository.addUnlock(
            chapter = genesisOne,
            source = ListeningUnlockSource.FREE,
        )

        // When
        val isOpen = useCase(genesisOne)

        // Then
        assertTrue(isOpen)
    }

    @Test
    fun `GIVEN an account the server said is unlimited WHEN checking a chapter THEN it is open without asking`() =
        runTest {
            // Given
            prepareScenario()
            unlockRepository.isUnlimited = true

            // When
            val isOpen = useCase(genesisOne)

            // Then
            assertTrue(isOpen)
            assertEquals(0, unlockRepository.statusRequestCount)
        }

    @Test
    fun `GIVEN a free user and a chapter not unlocked here WHEN checking it THEN it is closed without asking`() =
        runTest {
            // Given
            prepareScenario()

            // When
            val isOpen = useCase(genesisOne)

            // Then
            assertFalse(isOpen)
            assertEquals(0, unlockRepository.statusRequestCount)
        }

    @Test
    fun `GIVEN a failing check WHEN checking a chapter THEN lets the person listen`() = runTest {
        // Given
        prepareScenario(isProCheckFailing = true)

        // When
        val isOpen = useCase(genesisOne)

        // Then
        assertTrue(isOpen)
    }

    private fun prepareScenario(
        isPro: Boolean = false,
        isProCheckFailing: Boolean = false,
    ) {
        unlockRepository = FakeChapterListeningUnlockRepository(accountStatus = null)
        useCase = IsChapterOpenOnDeviceUseCase(
            isProUser = {
                if (isProCheckFailing) error("Billing unavailable")
                isPro
            },
            unlockRepository = unlockRepository,
        )
    }
}
