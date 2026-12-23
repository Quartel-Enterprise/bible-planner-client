package com.quare.bibleplanner.core.watch.presentation.episodes

import com.quare.bibleplanner.core.episodes.domain.model.EpisodeLanguageDetailsModel
import com.quare.bibleplanner.core.episodes.testing.languageDetails
import kotlin.test.Test
import kotlin.test.assertEquals

internal class EpisodeMinutesTest {
    @Test
    fun `GIVEN an episode of exact minutes WHEN calculating them THEN gives those minutes`() {
        // Given
        val details = detailsOf(durationSeconds = 600)

        // When
        val minutes = details.calculateMinutes()

        // Then
        assertEquals(10, minutes)
    }

    @Test
    fun `GIVEN an episode one second over the minute WHEN calculating the minutes THEN rounds up`() {
        // Given
        val details = detailsOf(durationSeconds = 601)

        // When
        val minutes = details.calculateMinutes()

        // Then
        assertEquals(11, minutes)
    }

    @Test
    fun `GIVEN an episode shorter than a minute WHEN calculating the minutes THEN gives one`() {
        // Given
        val details = detailsOf(durationSeconds = 40)

        // When
        val minutes = details.calculateMinutes()

        // Then
        assertEquals(1, minutes)
    }

    private fun detailsOf(durationSeconds: Int): EpisodeLanguageDetailsModel = languageDetails(
        title = "Introduction",
        durationSeconds = durationSeconds,
    )
}
