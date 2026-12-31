package com.quare.bibleplanner.core.inappupdate.domain.usecase.impl

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

internal class IsBackgroundWorkInProgressUseCaseTest {
    private var isListening = false
    private lateinit var useCase: IsBackgroundWorkInProgressUseCase

    @Test
    fun `GIVEN nothing under way WHEN asking THEN no work is in progress`() {
        // Given
        prepareScenario()

        // When
        val isInProgress = useCase()

        // Then
        assertFalse(isInProgress)
    }

    @Test
    fun `GIVEN a chapter being listened to WHEN asking THEN work is in progress`() {
        // Given
        prepareScenario(isListeningInProgress = true)

        // When
        val isInProgress = useCase()

        // Then
        assertTrue(isInProgress)
    }

    @Test
    fun `GIVEN a day study being generated WHEN asking THEN work is in progress`() {
        // Given
        prepareScenario(isDayStudyGenerating = true)

        // When
        val isInProgress = useCase()

        // Then
        assertTrue(isInProgress)
    }

    @Test
    fun `GIVEN a chapter study being generated WHEN asking THEN work is in progress`() {
        // Given
        prepareScenario(isChapterStudyGenerating = true)

        // When
        val isInProgress = useCase()

        // Then
        assertTrue(isInProgress)
    }

    @Test
    fun `GIVEN listening that ended since the last answer WHEN asking again THEN no work is in progress`() {
        // Given
        prepareScenario(isListeningInProgress = true)
        useCase()
        isListening = false

        // When
        val isInProgress = useCase()

        // Then
        assertFalse(isInProgress)
    }

    private fun prepareScenario(
        isListeningInProgress: Boolean = false,
        isDayStudyGenerating: Boolean = false,
        isChapterStudyGenerating: Boolean = false,
    ) {
        isListening = isListeningInProgress
        useCase = IsBackgroundWorkInProgressUseCase(
            isListeningInProgress = { isListening },
            isDayStudyGenerating = { isDayStudyGenerating },
            isChapterStudyGenerating = { isChapterStudyGenerating },
        )
    }
}
