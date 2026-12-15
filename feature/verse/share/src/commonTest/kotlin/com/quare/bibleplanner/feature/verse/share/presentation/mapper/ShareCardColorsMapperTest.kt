package com.quare.bibleplanner.feature.verse.share.presentation.mapper

import com.quare.bibleplanner.core.image.EncodedImage
import com.quare.bibleplanner.feature.verse.share.presentation.model.ShareCardBackground
import com.quare.bibleplanner.feature.verse.share.presentation.model.ShareCardBackgroundUiModel
import com.quare.bibleplanner.feature.verse.share.presentation.model.ShareCardColors
import com.quare.bibleplanner.feature.verse.share.presentation.model.ShareCardCustomColor
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

internal class ShareCardColorsMapperTest {
    @Test
    fun `GIVEN a preset WHEN mapping it to colors THEN keeps the ARGB values of the preset`() {
        // Given
        val preset = ShareCardBackgroundUiModel.Preset(ShareCardBackground.PARCHMENT)

        // When
        val colors = preset.toColors()

        // Then
        assertEquals(
            expected = ShareCardColors(
                startArgb = 0xFFF7EDDE,
                endArgb = 0xFFE9D5BD,
                textArgb = 0xFF3A2F22,
                subtitleArgb = 0xA63A2F22,
            ),
            actual = colors,
        )
    }

    @Test
    fun `GIVEN a photo WHEN mapping it to colors THEN uses white text over a black scrim darker at the bottom`() {
        // Given
        val photo = ShareCardBackgroundUiModel.Photo(
            EncodedImage(
                bytes = byteArrayOf(1),
                width = 1,
                height = 1,
            ),
        )

        // When
        val colors = photo.toColors()

        // Then
        assertEquals(
            expected = ShareCardColors(
                startArgb = 0x33000000,
                endArgb = 0xA6000000,
                textArgb = 0xFFFFFFFF,
                subtitleArgb = 0xB8FFFFFF,
            ),
            actual = colors,
        )
    }

    @Test
    fun `GIVEN a red hue at mid lightness WHEN mapping it to a swatch THEN returns the half saturated red`() {
        // Given
        val color = ShareCardCustomColor(
            hue = 0,
            lightness = 50,
        )

        // When
        val swatch = color.toSwatchArgb()

        // Then
        assertEquals(
            expected = 0xFFBF4040,
            actual = swatch,
        )
    }

    @Test
    fun `GIVEN a dark custom color WHEN mapping it to colors THEN uses white text with the light subtitle alpha`() {
        // Given
        val color = ShareCardCustomColor(
            hue = 0,
            lightness = 50,
        )

        // When
        val colors = ShareCardBackgroundUiModel.Custom(color).toColors()

        // Then
        assertEquals(
            expected = ShareCardColors(
                startArgb = 0xFFBF4040,
                endArgb = ShareCardCustomColor(
                    hue = 12,
                    lightness = 32,
                ).toSwatchArgb(),
                textArgb = 0xFFFFFFFF,
                subtitleArgb = 0xB8FFFFFF,
            ),
            actual = colors,
        )
    }

    @Test
    fun `GIVEN a light custom color WHEN mapping it to colors THEN the subtitle is the dark text at 65 percent`() {
        // Given
        val color = ShareCardCustomColor(
            hue = 0,
            lightness = 70,
        )

        // When
        val colors = ShareCardBackgroundUiModel.Custom(color).toColors()

        // Then
        assertEquals(
            expected = 0xA6000000 or (colors.textArgb and 0xFFFFFF),
            actual = colors.subtitleArgb,
        )
    }

    @Test
    fun `GIVEN every preset WHEN mapping it to colors THEN keeps the ARGB values of each preset`() {
        // Given
        val presets = ShareCardBackground.entries

        // When
        val colors = presets.map { preset -> ShareCardBackgroundUiModel.Preset(preset).toColors() }

        // Then
        assertEquals(
            expected = presets.map { preset ->
                ShareCardColors(
                    startArgb = preset.startArgb,
                    endArgb = preset.endArgb,
                    textArgb = preset.textArgb,
                    subtitleArgb = preset.subtitleArgb,
                )
            },
            actual = colors,
        )
    }

    @Test
    fun `GIVEN a light custom color WHEN mapping it THEN the gradient ends 12 hue further and 8 lighter`() {
        // Given
        val color = ShareCardCustomColor(
            hue = 200,
            lightness = 62,
        )

        // When
        val colors = ShareCardBackgroundUiModel.Custom(color).toColors()

        // Then
        assertEquals(
            expected = ShareCardCustomColor(
                hue = 212,
                lightness = 70,
            ).toSwatchArgb(),
            actual = colors.endArgb,
        )
    }

    @Test
    fun `GIVEN the lightest custom color WHEN mapping it THEN the gradient end stays at lightness 90`() {
        // Given
        val color = ShareCardCustomColor(
            hue = 200,
            lightness = 88,
        )

        // When
        val colors = ShareCardBackgroundUiModel.Custom(color).toColors()

        // Then
        assertEquals(
            expected = ShareCardCustomColor(
                hue = 212,
                lightness = 90,
            ).toSwatchArgb(),
            actual = colors.endArgb,
        )
    }

    @Test
    fun `GIVEN a very dark custom color WHEN mapping it THEN the gradient end stays at lightness 8`() {
        // Given
        val color = ShareCardCustomColor(
            hue = 100,
            lightness = 20,
        )

        // When
        val colors = ShareCardBackgroundUiModel.Custom(color).toColors()

        // Then
        assertEquals(
            expected = ShareCardCustomColor(
                hue = 112,
                lightness = 8,
            ).toSwatchArgb(),
            actual = colors.endArgb,
        )
    }

    @Test
    fun `GIVEN a hue near the end of the wheel WHEN mapping it THEN the shifted end hue wraps around`() {
        // Given
        val color = ShareCardCustomColor(
            hue = 355,
            lightness = 40,
        )

        // When
        val colors = ShareCardBackgroundUiModel.Custom(color).toColors()

        // Then
        assertEquals(
            expected = ShareCardCustomColor(
                hue = 7,
                lightness = 22,
            ).toSwatchArgb(),
            actual = colors.endArgb,
        )
    }

    @Test
    fun `GIVEN a custom color at lightness 62 WHEN mapping it to colors THEN uses a dark text`() {
        // Given
        val color = ShareCardCustomColor(
            hue = 200,
            lightness = 62,
        )

        // When
        val colors = ShareCardBackgroundUiModel.Custom(color).toColors()

        // Then
        assertNotEquals(
            illegal = WHITE_ARGB,
            actual = colors.textArgb,
        )
        assertTrue(colors.textArgb.channels().all { channel -> channel < DARK_CHANNEL_LIMIT })
    }

    @Test
    fun `GIVEN a custom color at lightness 61 WHEN mapping it to colors THEN uses white text`() {
        // Given
        val color = ShareCardCustomColor(
            hue = 200,
            lightness = 61,
        )

        // When
        val colors = ShareCardBackgroundUiModel.Custom(color).toColors()

        // Then
        assertEquals(
            expected = WHITE_ARGB,
            actual = colors.textArgb,
        )
    }

    @Test
    fun `GIVEN full lightness WHEN mapping it to a swatch THEN returns white`() {
        // Given
        val color = ShareCardCustomColor(
            hue = 180,
            lightness = 100,
        )

        // When
        val swatch = color.toSwatchArgb()

        // Then
        assertEquals(
            expected = WHITE_ARGB,
            actual = swatch,
        )
    }

    @Test
    fun `GIVEN zero lightness WHEN mapping it to a swatch THEN returns black`() {
        // Given
        val color = ShareCardCustomColor(
            hue = 180,
            lightness = 0,
        )

        // When
        val swatch = color.toSwatchArgb()

        // Then
        assertEquals(
            expected = 0xFF000000,
            actual = swatch,
        )
    }

    private fun Long.channels(): List<Long> =
        listOf(RED_SHIFT, GREEN_SHIFT, 0).map { shift -> (this shr shift) and 0xFF }

    private companion object {
        const val WHITE_ARGB = 0xFFFFFFFF
        const val RED_SHIFT = 16
        const val GREEN_SHIFT = 8

        // Why: a quarter of the full channel, well under any color drawn as a light background.
        const val DARK_CHANNEL_LIMIT = 0x40L
    }
}
