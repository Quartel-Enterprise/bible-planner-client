package com.quare.bibleplanner.windows.bridge.screen.verses

import com.quare.bibleplanner.core.verseannotations.domain.model.HighlightColor
import com.quare.bibleplanner.core.verseannotations.domain.model.PresetHighlightColor
import kotlin.test.Test
import kotlin.test.assertEquals

internal class MapHighlightColorTest {
    @Test
    fun `GIVEN a preset WHEN mapping it THEN has only its key`() {
        // Given
        val color = HighlightColor.Preset(PresetHighlightColor.TEAL)

        // When
        val state = color.toState()

        // Then
        assertEquals(
            HighlightColorState(
                key = "teal",
                hue = null,
                saturation = null,
                lightness = null,
            ),
            state,
        )
    }

    @Test
    fun `GIVEN a custom color of the default saturation WHEN mapping it THEN has its key and its values`() {
        // Given
        val color = HighlightColor.Custom(
            hue = 265,
            saturation = 80,
            lightness = 62,
        )

        // When
        val state = color.toState()

        // Then
        assertEquals(
            HighlightColorState(
                key = "c:265:62",
                hue = 265,
                saturation = 80,
                lightness = 62,
            ),
            state,
        )
    }

    @Test
    fun `GIVEN a custom color of another saturation WHEN mapping it THEN has that saturation beside its key`() {
        // Given
        val color = HighlightColor.Custom(
            hue = 265,
            saturation = 0,
            lightness = 62,
        )

        // When
        val state = color.toState()

        // Then
        assertEquals(
            HighlightColorState(
                key = "c:00265:062",
                hue = 265,
                saturation = 0,
                lightness = 62,
            ),
            state,
        )
    }
}
