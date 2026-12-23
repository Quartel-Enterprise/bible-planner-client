package com.quare.bibleplanner.core.watch.presentation.episodes

import com.quare.bibleplanner.core.episodes.domain.model.EpisodeFailureModel
import kotlin.test.Test
import kotlin.test.assertEquals

internal class WatchEpisodesUnavailableReasonTest {
    @Test
    fun `GIVEN no connection WHEN mapping the failure THEN the reason is the connection`() {
        // Given
        val failure = EpisodeFailureModel.NO_CONNECTION

        // When
        val reason = failure.toUnavailableReason()

        // Then
        assertEquals(WatchEpisodesUnavailableReason.NO_CONNECTION, reason)
    }

    @Test
    fun `GIVEN any other failure WHEN mapping it THEN the reason is not the connection`() {
        // Given
        val failures = EpisodeFailureModel.entries - EpisodeFailureModel.NO_CONNECTION

        // When
        val reasons = failures.map(EpisodeFailureModel::toUnavailableReason)

        // Then
        assertEquals(setOf(WatchEpisodesUnavailableReason.UNAVAILABLE), reasons.toSet())
    }
}
