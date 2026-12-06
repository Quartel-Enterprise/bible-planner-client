package com.quare.bibleplanner.core.verseannotations.domain.model

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

internal class HighlightColorTest {
    @Test
    fun `GIVEN a custom color at the default saturation WHEN reading its key THEN keeps the key it always had`() {
        // Given
        val color = HighlightColor.Custom(
            hue = 265,
            saturation = HighlightColor.Custom.DEFAULT_SATURATION,
            lightness = 62,
        )

        // When
        val key = color.key

        // Then
        assertEquals(
            expected = "c:265:62",
            actual = key,
        )
    }

    @Test
    fun `GIVEN a custom color at another saturation WHEN reading its key THEN carries it as leading zeros`() {
        // Given
        val color = HighlightColor.Custom(
            hue = 265,
            saturation = 45,
            lightness = 62,
        )

        // When
        val key = color.key

        // Then
        assertEquals(
            expected = "c:000000265:00000062",
            actual = key,
        )
    }

    @Test
    fun `GIVEN a custom key with leading zeros WHEN parsing it THEN returns the color with their saturation`() {
        // Given
        val key = "c:00210:050"

        // When
        val color = HighlightColor.fromKey(key)

        // Then
        assertEquals(
            expected = HighlightColor.Custom(
                hue = 210,
                saturation = 0,
                lightness = 50,
            ),
            actual = color,
        )
    }

    @Test
    fun `GIVEN a zero hue and lightness with leading zeros WHEN parsing THEN counts the zeros before the last digit`() {
        // Given
        val key = "c:00:000"

        // When
        val color = HighlightColor.fromKey(key)

        // Then
        assertEquals(
            expected = HighlightColor.Custom(
                hue = 0,
                saturation = 92,
                lightness = 0,
            ),
            actual = color,
        )
    }

    @Test
    fun `GIVEN more leading zeros than any saturation WHEN parsing THEN falls back to the default saturation`() {
        // Given
        val key = "c:00000000000210:0000000000050"

        // When
        val color = HighlightColor.fromKey(key)

        // Then
        assertEquals(
            expected = HighlightColor.Custom(
                hue = 210,
                saturation = HighlightColor.Custom.DEFAULT_SATURATION,
                lightness = 50,
            ),
            actual = color,
        )
    }

    @Test
    fun `GIVEN a preset key WHEN parsing it THEN returns its preset color`() {
        // Given
        val key = "yellow"

        // When
        val color = HighlightColor.fromKey(key)

        // Then
        assertEquals(
            expected = HighlightColor.Preset(PresetHighlightColor.YELLOW),
            actual = color,
        )
    }

    @Test
    fun `GIVEN a custom key WHEN parsing it THEN returns a custom color with its components`() {
        // Given
        val key = "c:120:45"

        // When
        val color = HighlightColor.fromKey(key)

        // Then
        assertEquals(
            expected = HighlightColor.Custom(
                hue = 120,
                saturation = HighlightColor.Custom.DEFAULT_SATURATION,
                lightness = 45,
            ),
            actual = color,
        )
    }

    @Test
    fun `GIVEN an unrecognized key WHEN parsing it THEN returns null`() {
        // Given
        val key = "c:not-a-hue:45"

        // When
        val color = HighlightColor.fromKey(key)

        // Then
        assertNull(color)
    }
}
