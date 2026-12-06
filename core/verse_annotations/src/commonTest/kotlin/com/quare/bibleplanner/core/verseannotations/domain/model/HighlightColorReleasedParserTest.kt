package com.quare.bibleplanner.core.verseannotations.domain.model

import kotlin.test.Test
import kotlin.test.assertEquals

/*
 * Why: versions 2.9 to 2.15 are in the stores and keep reading the highlights this version syncs. Their parser is
 * copied below as it shipped, so the keys this version writes are proved to still give them the same hue and
 * lightness, which they draw at the saturation they always used.
 */
internal class HighlightColorReleasedParserTest {
    private val hues = 0..360
    private val saturations = HighlightColor.Custom.MIN_SATURATION..HighlightColor.Custom.MAX_SATURATION
    private val lightnesses = HighlightColor.Custom.MIN_LIGHTNESS..HighlightColor.Custom.MAX_LIGHTNESS

    @Test
    fun `GIVEN every colour the picker keeps WHEN a released version parses its key THEN reads hue and lightness`() {
        // Given
        val colors = getEveryColor()

        // When
        val unreadColors = colors.filter { color ->
            parseAsReleased(color.key) != ReleasedCustom(
                hue = color.hue,
                lightness = color.lightness,
            )
        }

        // Then
        assertEquals(
            expected = emptyList(),
            actual = unreadColors.toList(),
        )
    }

    @Test
    fun `GIVEN every colour at the released saturation WHEN reading its key THEN it is the key old versions write`() {
        // Given
        val colors = getEveryColor().filter { color -> color.saturation == HighlightColor.Custom.DEFAULT_SATURATION }

        // When
        val changedKeys = colors.filter { color ->
            color.key != ReleasedCustom(
                hue = color.hue,
                lightness = color.lightness,
            ).key
        }

        // Then
        assertEquals(
            expected = emptyList(),
            actual = changedKeys.toList(),
        )
    }

    @Test
    fun `GIVEN every colour the picker can keep WHEN parsing its key THEN returns the colour with its saturation`() {
        // Given
        val colors = getEveryColor()

        // When
        val changedColors = colors.filter { color -> HighlightColor.fromKey(color.key) != color }

        // Then
        assertEquals(
            expected = emptyList(),
            actual = changedColors.toList(),
        )
    }

    @Test
    fun `GIVEN every key a released version writes WHEN parsing it THEN returns it at the released saturation`() {
        // Given
        val releasedColors = hues.flatMap { hue ->
            lightnesses.map { lightness ->
                ReleasedCustom(
                    hue = hue,
                    lightness = lightness,
                )
            }
        }

        // When
        val changedColors = releasedColors.filter { released ->
            HighlightColor.fromKey(released.key) != HighlightColor.Custom(
                hue = released.hue,
                saturation = HighlightColor.Custom.DEFAULT_SATURATION,
                lightness = released.lightness,
            )
        }

        // Then
        assertEquals(
            expected = emptyList(),
            actual = changedColors,
        )
    }

    /*
     * Why: the zeros of a key depend on the saturation alone, and the digits after them on the hue and the lightness
     * alone. So every hue and lightness at the saturations around the default and at both ends, plus every saturation
     * at the shortest and longest hues and lightnesses, covers every shape a key takes at a fraction of the two
     * million colours.
     */
    private fun getEveryColor(): Sequence<HighlightColor.Custom> = createColors(
        hues = hues,
        saturations = listOf(
            HighlightColor.Custom.MIN_SATURATION,
            HighlightColor.Custom.DEFAULT_SATURATION - 1,
            HighlightColor.Custom.DEFAULT_SATURATION,
            HighlightColor.Custom.DEFAULT_SATURATION + 1,
            HighlightColor.Custom.MAX_SATURATION,
        ),
        lightnesses = lightnesses,
    ) + createColors(
        hues = listOf(0, 7, 45, 265, 360),
        saturations = saturations,
        lightnesses = listOf(0, 5, lightnesses.first, lightnesses.last, 100),
    )

    private fun createColors(
        hues: Iterable<Int>,
        saturations: Iterable<Int>,
        lightnesses: Iterable<Int>,
    ): Sequence<HighlightColor.Custom> = hues.asSequence().flatMap { hue ->
        saturations.asSequence().flatMap { saturation ->
            lightnesses.asSequence().map { lightness ->
                HighlightColor.Custom(
                    hue = hue,
                    saturation = saturation,
                    lightness = lightness,
                )
            }
        }
    }

    // The custom colour of versions 2.9 to 2.15, with the key they write.
    private data class ReleasedCustom(
        val hue: Int,
        val lightness: Int,
    ) {
        val key: String = listOf("c", hue, lightness).joinToString(":")
    }

    // HighlightColor.fromKey as tags 2.9.0 to 2.15.0 have it; a null hides the highlight on those versions.
    private fun parseAsReleased(key: String): ReleasedCustom? {
        val parts = key.split(":")
        if (parts.size != 3 || parts.first() != "c") return null
        val hue = parts[1].toIntOrNull() ?: return null
        val lightness = parts[2].toIntOrNull() ?: return null
        return ReleasedCustom(
            hue = hue,
            lightness = lightness,
        )
    }
}
