package com.quare.bibleplanner.windows.bridge.screen.episodes

import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodePlayerStatus
import com.quare.bibleplanner.windows.bridge.contract.readContractLines
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals

internal class EpisodeBarStateTest {
    @Test
    fun `GIVEN a playing episode WHEN encoding it THEN writes the names the app reads`() {
        // Given
        val state = EpisodeBarState(
            playing = EpisodePlayingState(
                title = "The creation",
                seriesTitle = "Genesis",
                episodeNumber = 1,
                status = EpisodePlayerStatus.PLAYING,
                percent = 12.5f,
            ),
        )

        // When
        val json = Json.encodeToString(EpisodeBarState.serializer(), state)

        // Then
        assertEquals(readContractLines("episode-bar-state.json").single(), json)
    }
}
