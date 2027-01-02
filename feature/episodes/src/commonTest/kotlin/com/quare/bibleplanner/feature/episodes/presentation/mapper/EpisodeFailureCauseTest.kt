package com.quare.bibleplanner.feature.episodes.presentation.mapper

import com.quare.bibleplanner.core.connection.domain.model.ConnectionFailureCause
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeFailureModel
import kotlin.test.Test
import kotlin.test.assertEquals

internal class EpisodeFailureCauseTest {
    @Test
    fun `GIVEN every episode failure WHEN mapping THEN only the connection ones have a cause`() {
        // Given
        val expected = mapOf(
            EpisodeFailureModel.NO_CONNECTION to ConnectionFailureCause.OFFLINE,
            EpisodeFailureModel.NO_ANSWER to ConnectionFailureCause.UNCONFIRMED,
            EpisodeFailureModel.LOGIN_REQUIRED to null,
            EpisodeFailureModel.PRO_REQUIRED to null,
            EpisodeFailureModel.NOT_FOUND to null,
            EpisodeFailureModel.UNAVAILABLE to null,
            EpisodeFailureModel.SLOW_NETWORK to ConnectionFailureCause.SLOW_NETWORK,
            EpisodeFailureModel.CAPTIVE_PORTAL to ConnectionFailureCause.CAPTIVE_PORTAL,
            EpisodeFailureModel.WRONG_CLOCK to ConnectionFailureCause.WRONG_CLOCK,
            EpisodeFailureModel.SERVER_TROUBLE to ConnectionFailureCause.SERVER,
            EpisodeFailureModel.APP_CHECK_REJECTED to null,
        )

        // When
        val causes = EpisodeFailureModel.entries.associateWith { failure -> failure.toConnectionFailureCauseOrNull() }

        // Then
        assertEquals(expected, causes)
    }
}
