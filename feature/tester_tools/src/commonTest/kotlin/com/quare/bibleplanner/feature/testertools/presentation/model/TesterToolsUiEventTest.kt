package com.quare.bibleplanner.feature.testertools.presentation.model

import com.quare.bibleplanner.core.provider.analytics.domain.model.EventAnalytics
import com.quare.bibleplanner.feature.testertools.domain.model.TesterQuota
import kotlin.test.Test
import kotlin.test.assertEquals

internal class TesterToolsUiEventTest {
    @Test
    fun `GIVEN every event of the screen WHEN reading their analytics THEN none is tracked`() {
        // Given
        val events = listOf(
            TesterToolsUiEvent.OnResetClick(TesterQuota.CHAT),
            TesterToolsUiEvent.OnExhaustClick(TesterQuota.CHAT),
            TesterToolsUiEvent.OnResetAllClick,
            TesterToolsUiEvent.OnRetryClick,
            TesterToolsUiEvent.OnDismiss,
        )

        // When
        val analytics = events.map(TesterToolsUiEvent::analytics)

        // Then
        assertEquals(
            expected = List<EventAnalytics>(5) { EventAnalytics.NotTracked },
            actual = analytics,
        )
    }
}
