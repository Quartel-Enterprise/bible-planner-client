package com.quare.bibleplanner.windows.bridge.screen.verses

import com.quare.bibleplanner.core.model.font.ShareCardFont
import com.quare.bibleplanner.windows.bridge.contract.readContractLines
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals

internal class ShareImageStateTest {
    @Test
    fun `GIVEN a card WHEN encoding it THEN writes the names the app reads`() {
        // Given
        val colors = CardColorsState(
            start = 0xFF4D5C96,
            end = 0xFFA4699E,
            text = 0xFFFFFFFF,
            subtitle = 0xB8FFFFFF,
        )
        val state = ShareImageState(
            isReady = true,
            quote = "A verse",
            reference = "Genesis 2:4",
            versionAbbreviation = "NVI",
            fileName = "bible_planner_gen_2_4.png",
            colors = colors,
            backgrounds = listOf(
                CardBackgroundState(
                    key = "VIOLET",
                    colors = colors,
                    isSelected = true,
                ),
            ),
            font = ShareCardFont.LORA,
            fonts = listOf(ShareCardFont.LORA, ShareCardFont.DM_SERIF),
            hasStreak = true,
            streakDays = 7,
            hasWatermark = true,
            customColor = CardCustomColorState(
                hue = 265,
                saturation = 50,
                lightness = 42,
                lowestLightness = 20,
                highestLightness = 80,
                isSelected = true,
                isPickerOpen = true,
            ),
            photoPath = "C:/photo.jpg",
            isPro = true,
        )

        // When
        val json = Json.encodeToString(ShareImageState.serializer(), state)

        // Then
        assertEquals(readContractLines("share-image-state.json").single(), json)
    }
}
