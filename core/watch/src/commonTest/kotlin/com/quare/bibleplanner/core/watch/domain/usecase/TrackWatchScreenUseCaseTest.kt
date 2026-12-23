package com.quare.bibleplanner.core.watch.domain.usecase

import com.quare.bibleplanner.core.watch.domain.model.WatchScreen
import kotlin.test.Test
import kotlin.test.assertEquals

internal class TrackWatchScreenUseCaseTest {
    @Test
    fun `GIVEN a watch screen WHEN it is shown THEN tracks its screen view`() {
        // Given
        val events = mutableListOf<Pair<String, Map<String, Any>>>()
        val trackWatchScreen = TrackWatchScreenUseCase(
            trackEvent = { name, params -> events += name to params },
        )

        // When
        trackWatchScreen(WatchScreen.DAY)

        // Then
        assertEquals(
            expected = listOf<Pair<String, Map<String, Any>>>(
                "screen_view" to mapOf(
                    "screen_name" to "watch_day",
                    "screen_class" to "screen",
                ),
            ),
            actual = events,
        )
    }
}
