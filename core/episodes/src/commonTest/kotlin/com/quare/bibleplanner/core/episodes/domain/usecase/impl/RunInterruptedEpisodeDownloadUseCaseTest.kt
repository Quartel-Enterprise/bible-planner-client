package com.quare.bibleplanner.core.episodes.domain.usecase.impl

import com.quare.bibleplanner.core.episodes.domain.model.EpisodeDownloadKeyModel
import com.quare.bibleplanner.core.episodes.fake.FakeEpisodeDownloadCoordinator
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.utils.locale.Language
import kotlinx.coroutines.test.runTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

internal class RunInterruptedEpisodeDownloadUseCaseTest {
    private val key = EpisodeDownloadKeyModel(
        bookId = BookId.GEN,
        episode = 1,
        language = Language.ENGLISH,
    )
    private lateinit var useCase: RunInterruptedEpisodeDownloadUseCase
    private lateinit var coordinator: FakeEpisodeDownloadCoordinator
    private lateinit var calls: MutableList<String>

    @BeforeTest
    fun setUp() {
        calls = mutableListOf()
        coordinator = FakeEpisodeDownloadCoordinator(
            isSupported = true,
            calls = calls,
        )
        useCase = RunInterruptedEpisodeDownloadUseCase(coordinator)
    }

    @Test
    fun `GIVEN a stopped download WHEN running it THEN asks the coordinator to run that key`() = runTest {
        // When
        useCase(key)

        // Then
        assertEquals(listOf("runInterrupted $key"), calls)
    }

    @Test
    fun `GIVEN a download still stopped after running WHEN running it THEN tells it is still stopped`() = runTest {
        // Given
        coordinator.isStillInterrupted = true

        // When
        val isStillInterrupted = useCase(key)

        // Then
        assertTrue(isStillInterrupted)
    }
}
