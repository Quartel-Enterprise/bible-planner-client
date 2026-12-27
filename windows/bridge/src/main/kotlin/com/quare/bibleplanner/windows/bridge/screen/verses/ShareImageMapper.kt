package com.quare.bibleplanner.windows.bridge.screen.verses

import com.quare.bibleplanner.core.model.font.ShareCardFont
import com.quare.bibleplanner.feature.verse.share.presentation.mapper.toColors
import com.quare.bibleplanner.feature.verse.share.presentation.model.ShareCardBackground
import com.quare.bibleplanner.feature.verse.share.presentation.model.ShareCardBackgroundUiModel
import com.quare.bibleplanner.feature.verse.share.presentation.model.ShareCardCustomColor
import com.quare.bibleplanner.feature.verse.share.presentation.model.ShareVerseUiAction
import com.quare.bibleplanner.feature.verse.share.presentation.model.ShareVerseUiEvent
import com.quare.bibleplanner.feature.verse.share.presentation.model.ShareVerseUiState
import io.github.vinceglb.filekit.PlatformFile
import java.io.File
import kotlin.math.roundToInt

internal class ShareImageMapper {
    fun mapState(
        state: ShareVerseUiState,
        fileName: String,
        photoPath: String?,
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
        customColor = CardCustomColorState(
            hue = state.customColor.hue,
            saturation = (ShareCardCustomColor.SATURATION * PERCENT).roundToInt(),
            lightness = state.customColor.lightness,
            lowestLightness = ShareCardCustomColor.MIN_LIGHTNESS,
            highestLightness = ShareCardCustomColor.MAX_LIGHTNESS,
            isSelected = state.background is ShareCardBackgroundUiModel.Custom,
            isPickerOpen = state.isColorPickerOpen,
        ),
        photoPath = photoPath,
        isPro = state.isProUser,
    )

    // Why: null for what the app does by itself, with the image and the text it already has.
    fun mapActionOrNull(action: ShareVerseUiAction): ShareImageAction? = when (action) {
        ShareVerseUiAction.LaunchPhotoPicker -> ShareImageAction.PickPhoto

        ShareVerseUiAction.NotifyPhotoLoadFailed -> ShareImageAction.PhotoFailed

        is ShareVerseUiAction.ShareText,
        is ShareVerseUiAction.ShareImage,
        is ShareVerseUiAction.SaveImage,
        -> null
    }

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

        ShareImageEvent.ToggleWatermark -> ShareVerseUiEvent.OnWatermarkToggleClick

        ShareImageEvent.ToggleCustomColor -> ShareVerseUiEvent.OnCustomColorClick

        is ShareImageEvent.ChangeCustomColor -> ShareVerseUiEvent.OnCustomColorChange(
            hue = event.hue,
            lightness = event.lightness,
        )

        ShareImageEvent.OpenPhotos -> ShareVerseUiEvent.OnPhotoBackgroundClick

        is ShareImageEvent.PickPhoto -> ShareVerseUiEvent.OnPhotoPicked(PlatformFile(File(event.path)))

        ShareImageEvent.FailPhoto -> ShareVerseUiEvent.OnPhotoDecodeFailed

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

    private companion object {
        const val PERCENT = 100
    }
}
