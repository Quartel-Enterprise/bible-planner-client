package com.quare.bibleplanner.windows.bridge.screen.readingplan

import com.quare.bibleplanner.feature.readingplan.presentation.model.ReadingPlanUiAction
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

internal class ReadingPlanActionMapperTest {
    private val mapper = ReadingPlanActionMapper()

    @Test
    fun `GIVEN no progress to delete WHEN mapping the action THEN tells the app so`() {
        // Given
        val uiAction = ReadingPlanUiAction.ShowNoProgressToDelete

        // When
        val action = mapper.mapOrNull(uiAction)

        // Then
        assertEquals(ReadingPlanAction.NoProgressToDelete, action)
    }

    @Test
    fun `GIVEN a link to open WHEN mapping the action THEN there is none for the app`() {
        // Given
        val uiAction = ReadingPlanUiAction.OpenLink(url = "https://example.com")

        // When
        val action = mapper.mapOrNull(uiAction)

        // Then
        assertNull(action)
    }
}
