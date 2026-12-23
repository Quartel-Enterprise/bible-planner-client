package com.quare.bibleplanner.core.chapterlistening.domain.usecase.impl

import com.quare.bibleplanner.core.chapterlistening.domain.model.ChapterListeningAvailabilityModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

// Why the availability is what it is lives in ObserveChapterListeningAvailabilityUseCaseTest; this only maps it.
@OptIn(ExperimentalCoroutinesApi::class)
internal class ObserveIsChapterListeningEnabledUseCaseTest {
    private lateinit var useCase: ObserveIsChapterListeningEnabledUseCase
    private lateinit var availability: MutableStateFlow<ChapterListeningAvailabilityModel>

    @Test
    fun `GIVEN listening available WHEN observing THEN listening is on`() = runTest {
        // Given
        prepareScenario(ChapterListeningAvailabilityModel.AVAILABLE)

        // When
        val isEnabled = useCase().first()

        // Then
        assertTrue(isEnabled)
    }

    @Test
    fun `GIVEN a version that is not enabled WHEN observing THEN listening is off`() = runTest {
        // Given
        prepareScenario(ChapterListeningAvailabilityModel.VERSION_NOT_ENABLED)

        // When
        val isEnabled = useCase().first()

        // Then
        assertFalse(isEnabled)
    }

    @Test
    fun `GIVEN listening paused WHEN observing THEN listening is off`() = runTest {
        // Given
        prepareScenario(ChapterListeningAvailabilityModel.PAUSED)

        // When
        val isEnabled = useCase().first()

        // Then
        assertFalse(isEnabled)
    }

    @Test
    fun `GIVEN an observer of a version not enabled WHEN listening is paused THEN does not repeat off`() =
        runTest {
            // Given
            prepareScenario(ChapterListeningAvailabilityModel.VERSION_NOT_ENABLED)
            val values = mutableListOf<Boolean>()
            backgroundScope.launch { useCase().collect(values::add) }
            runCurrent()

            // When
            availability.value = ChapterListeningAvailabilityModel.PAUSED
            runCurrent()

            // Then
            assertEquals(listOf(false), values)
        }

    private fun prepareScenario(initialAvailability: ChapterListeningAvailabilityModel) {
        availability = MutableStateFlow(initialAvailability)
        useCase = ObserveIsChapterListeningEnabledUseCase(observeChapterListeningAvailability = { availability })
    }
}
