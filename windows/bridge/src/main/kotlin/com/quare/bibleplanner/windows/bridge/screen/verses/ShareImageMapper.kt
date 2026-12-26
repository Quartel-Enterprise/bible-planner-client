package com.quare.bibleplanner.windows.bridge.screen.verses

import com.quare.bibleplanner.core.model.font.ShareCardFont
import com.quare.bibleplanner.feature.verse.share.presentation.mapper.toColors
import com.quare.bibleplanner.feature.verse.share.presentation.model.ShareCardBackground
import com.quare.bibleplanner.feature.verse.share.presentation.model.ShareCardBackgroundUiModel
import com.quare.bibleplanner.feature.verse.share.presentation.model.ShareVerseUiEvent
import com.quare.bibleplanner.feature.verse.share.presentation.model.ShareVerseUiState

internal class ShareImageMapper {
    fun mapState(
        state: ShareVerseUiState,
        fileName: String,
    ): ShareImageState = ShareImageState(
        isReady = state.isReady,
        quote = state.quote,
        reference = state.reference,
        versionAbbreviation = state.versionAbbreviation,
        fileName = fileName,
        colors = state.background.toColorsState(),
        backgrounds = ShareCardBackground.entries.map { background ->
            val preset = ShareCardBackgroundUiModel.Preset(background)
            CardBackgroundState(
                key = background.name,
                colors = preset.toColorsState(),
                isSelected = state.background == preset,
            )
        },
        font = state.font,
        fonts = ShareCardFont.entries,
        hasStreak = state.streakDays > 0,
        streakDays = state.streakDays.takeIf { days -> state.isStreakShown && days > 0 },
        hasWatermark = state.isWatermarkShown,
    )

    /*
     * Why: null for a background this app doesn't know. The app has the image and hands it to Windows by itself, so what
     * it shared or saved only tells the ViewModel, which would send the same bytes back.
     */
    fun mapEventOrNull(event: ShareImageEvent): ShareVerseUiEvent? = when (event) {
        is ShareImageEvent.SelectBackground ->
            ShareCardBackground.entries
                .find { background -> background.name == event.key }
                ?.let(ShareVerseUiEvent::OnBackgroundClick)

        is ShareImageEvent.SelectFont -> ShareVerseUiEvent.OnFontClick(event.font)

        ShareImageEvent.ToggleStreak -> ShareVerseUiEvent.OnStreakToggleClick

        ShareImageEvent.Shared -> ShareVerseUiEvent.OnShareImageReady(imageBytes = ByteArray(0))

        ShareImageEvent.Saved -> ShareVerseUiEvent.OnDownloadImageReady(imageBytes = ByteArray(0))

        ShareImageEvent.Dismiss -> ShareVerseUiEvent.OnDismiss
    }

    private fun ShareCardBackgroundUiModel.toColorsState(): CardColorsState {
        val colors = toColors()
        return CardColorsState(
            start = colors.startArgb,
            end = colors.endArgb,
            text = colors.textArgb,
            subtitle = colors.subtitleArgb,
        )
    }
}
