package com.quare.bibleplanner.core.episodes.domain.usecase.impl

import com.quare.bibleplanner.core.episodes.fake.FakeEpisodeDownloadCoordinator
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals

internal class ResumeInterruptedEpisodeDownloadsUseCaseTest {
    private lateinit var useCase: ResumeInterruptedEpisodeDownloadsUseCase
    private lateinit var calls: MutableList<String>

    @BeforeTest
    fun setUp() {
        calls = mutableListOf()
        useCase = ResumeInterruptedEpisodeDownloadsUseCase(
            FakeEpisodeDownloadCoordinator(
                isSupported = true,
                calls = calls,
            ),
        )
    }

    @Test
    fun `GIVEN stopped downloads WHEN resuming them THEN asks the coordinator to resume them`() {
        // When
        useCase()

        // Then
        assertEquals(listOf("resumeInterrupted"), calls)
    }
}
