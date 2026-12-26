package com.quare.bibleplanner.windows.bridge.screen.verses

import com.quare.bibleplanner.core.model.font.ShareCardFont
import com.quare.bibleplanner.feature.verse.share.presentation.mapper.toColors
import com.quare.bibleplanner.feature.verse.share.presentation.model.ShareCardBackground
import com.quare.bibleplanner.feature.verse.share.presentation.model.ShareCardBackgroundUiModel
import com.quare.bibleplanner.feature.verse.share.presentation.model.ShareCardColors
import com.quare.bibleplanner.feature.verse.share.presentation.model.ShareCardCustomColor
import com.quare.bibleplanner.feature.verse.share.presentation.model.ShareVerseUiEvent
import com.quare.bibleplanner.feature.verse.share.presentation.model.ShareVerseUiState
import kotlin.test.Test
import kotlin.test.assertEquals

internal class ShareImageMapperTest {
    private val mapper = ShareImageMapper()
    private val fileName = "bible_planner_gen_2_4.png"
    private val customColor = ShareCardCustomColor(
        hue = 200,
        lightness = 50,
    )

    @Test
    fun `GIVEN a passage WHEN mapping the card THEN has what it shows and the name of its file`() {
        // Given
        val state = state(font = ShareCardFont.CAVEAT)

        // When
        val card = map(state)

        // Then
        assertEquals("A verse", card.quote)
        assertEquals("Genesis 2:4", card.reference)
        assertEquals("NVI", card.versionAbbreviation)
        assertEquals(fileName, card.fileName)
        assertEquals(ShareCardFont.CAVEAT, card.font)
    }

    @Test
    fun `GIVEN any card WHEN mapping it THEN lists every font in order`() {
        // Given
        val state = state()

        // When
        val fonts = map(state).fonts

        // Then
        assertEquals(
            listOf(
                ShareCardFont.LORA,
                ShareCardFont.PLAYFAIR,
                ShareCardFont.DM_SERIF,
                ShareCardFont.GARAMOND,
                ShareCardFont.CAVEAT,
                ShareCardFont.MONTSERRAT,
            ),
            fonts,
        )
    }

    @Test
    fun `GIVEN a passage that loads and one that loaded WHEN mapping the card THEN only the second is ready`() {
        // Given
        val states = listOf(false, true).map { isReady -> state(isReady = isReady) }

        // When
        val ready = states.map { state -> map(state).isReady }

        // Then
        assertEquals(listOf(false, true), ready)
    }

    @Test
    fun `GIVEN a card with the watermark and one without WHEN mapping it THEN only the first has it`() {
        // Given
        val states = listOf(true, false).map { isShown -> state(isWatermarkShown = isShown) }

        // When
        val watermarks = states.map { state -> map(state).hasWatermark }

        // Then
        assertEquals(listOf(true, false), watermarks)
    }

    @Test
    fun `GIVEN any card WHEN mapping it THEN has the eight presets with their colors`() {
        // Given
        val state = state()

        // When
        val colorsByKey = map(state).backgrounds.map { background -> background.key to background.colors }

        // Then
        assertEquals(8, colorsByKey.size)
        assertEquals(
            ShareCardBackground.entries.map { background ->
                background.name to CardColorsState(
                    start = background.startArgb,
                    end = background.endArgb,
                    text = background.textArgb,
                    subtitle = background.subtitleArgb,
                )
            },
            colorsByKey,
        )
    }

    @Test
    fun `GIVEN a preset background WHEN mapping the card THEN only that one is selected and gives its colors`() {
        // Given
        val state = state(background = ShareCardBackgroundUiModel.Preset(ShareCardBackground.MIDNIGHT))

        // When
        val card = map(state)

        // Then
        assertEquals(listOf("MIDNIGHT"), card.selectedKeys())
        assertEquals(
            CardColorsState(
                start = 0xFF181F38,
                end = 0xFF0C0E1A,
                text = 0xFFE8E9F4,
                subtitle = 0x99E8E9F4,
            ),
            card.colors,
        )
    }

    @Test
    fun `GIVEN a custom color WHEN mapping the card THEN no preset is selected and has the colors of that one`() {
        // Given
        val background = ShareCardBackgroundUiModel.Custom(customColor)

        // When
        val card = map(state(background = background))

        // Then
        assertEquals(emptyList(), card.selectedKeys())
        assertEquals(background.toColors().toExpectedState(), card.colors)
    }

    @Test
    fun `GIVEN a streak on the card and off it WHEN mapping the card THEN only the first shows its days`() {
        // Given
        val states = listOf(true, false).map { isShown ->
            state(
                streakDays = 7,
                isStreakShown = isShown,
            )
        }

        // When
        val streaks = states.map(::map).map { card -> card.hasStreak to card.streakDays }

        // Then
        assertEquals(listOf(true to 7, true to null), streaks)
    }

    @Test
    fun `GIVEN no streak WHEN mapping the card THEN there is none to show even with it turned on`() {
        // Given
        val state = state(
            streakDays = 0,
            isStreakShown = true,
        )

        // When
        val card = map(state)

        // Then
        assertEquals(false to null, card.hasStreak to card.streakDays)
    }

    @Test
    fun `GIVEN a streak of one day WHEN mapping the card THEN there is a streak to show`() {
        // Given
        val state = state(
            streakDays = 1,
            isStreakShown = true,
        )

        // When
        val card = map(state)

        // Then
        assertEquals(true to 1, card.hasStreak to card.streakDays)
    }

    @Test
    fun `GIVEN every event WHEN mapping THEN each becomes the one of the shared ViewModel without an image`() {
        // Given
        val imageEvents = listOf(
            ShareImageEvent.SelectBackground(key = "FOREST"),
            ShareImageEvent.SelectFont(font = ShareCardFont.DM_SERIF),
            ShareImageEvent.ToggleStreak,
            ShareImageEvent.Shared,
            ShareImageEvent.Saved,
            ShareImageEvent.Dismiss,
        )

        // When
        val events = imageEvents.map(mapper::mapEventOrNull)

        // Then
        assertEquals(
            listOf<ShareVerseUiEvent?>(
                ShareVerseUiEvent.OnBackgroundClick(ShareCardBackground.FOREST),
                ShareVerseUiEvent.OnFontClick(ShareCardFont.DM_SERIF),
                ShareVerseUiEvent.OnStreakToggleClick,
                ShareVerseUiEvent.OnShareImageReady(byteArrayOf()),
                ShareVerseUiEvent.OnDownloadImageReady(byteArrayOf()),
                ShareVerseUiEvent.OnDismiss,
            ),
            events,
        )
    }

    @Test
    fun `GIVEN backgrounds the app does not know WHEN selecting them THEN there is no event`() {
        // Given
        val keys = listOf("", "NEON")

        // When
        val events = keys.mapNotNull { key ->
            mapper.mapEventOrNull(ShareImageEvent.SelectBackground(key = key))
        }

        // Then
        assertEquals(emptyList(), events)
    }

    private fun map(state: ShareVerseUiState): ShareImageState = mapper.mapState(
        state = state,
        fileName = fileName,
    )

    private fun ShareImageState.selectedKeys(): List<String> = backgrounds
        .filter(CardBackgroundState::isSelected)
        .map(CardBackgroundState::key)

    private fun ShareCardColors.toExpectedState(): CardColorsState = CardColorsState(
        start = startArgb,
        end = endArgb,
        text = textArgb,
        subtitle = subtitleArgb,
    )

    private fun state(
        background: ShareCardBackgroundUiModel = ShareCardBackgroundUiModel.Preset(ShareCardBackground.VIOLET),
        font: ShareCardFont = ShareCardFont.LORA,
        isReady: Boolean = true,
        isWatermarkShown: Boolean = true,
        streakDays: Int = 0,
        isStreakShown: Boolean = false,
    ): ShareVerseUiState = ShareVerseUiState(
        quote = "A verse",
        reference = "Genesis 2:4",
        versionAbbreviation = "NVI",
        shareText = "Genesis 2:4 NVI\nA verse",
        background = background,
        customColor = customColor,
        isColorPickerOpen = false,
        font = font,
        isWatermarkShown = isWatermarkShown,
        streakDays = streakDays,
        isStreakShown = isStreakShown,
        isProUser = false,
        isReady = isReady,
    )
}
