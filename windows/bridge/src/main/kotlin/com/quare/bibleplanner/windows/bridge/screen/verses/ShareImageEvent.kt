package com.quare.bibleplanner.windows.bridge.screen.verses

import com.quare.bibleplanner.core.model.font.ShareCardFont
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
internal sealed interface ShareImageEvent {
    @Serializable
    @SerialName("selectBackground")
    data class SelectBackground(
        val key: String,
    ) : ShareImageEvent

    @Serializable
    @SerialName("selectFont")
    data class SelectFont(
        val font: ShareCardFont,
    ) : ShareImageEvent

    @Serializable
    @SerialName("toggleStreak")
    data object ToggleStreak : ShareImageEvent

    @Serializable
    @SerialName("toggleWatermark")
    data object ToggleWatermark : ShareImageEvent

    // Why: takes the custom color and opens its sliders, or closes them.
    @Serializable
    @SerialName("toggleCustomColor")
    data object ToggleCustomColor : ShareImageEvent

    @Serializable
    @SerialName("changeCustomColor")
    data class ChangeCustomColor(
        val hue: Int,
        val lightness: Int,
    ) : ShareImageEvent

    @Serializable
    @SerialName("openPhotos")
    data object OpenPhotos : ShareImageEvent

    @Serializable
    @SerialName("pickPhoto")
    data class PickPhoto(
        val path: String,
    ) : ShareImageEvent

    // Why: the app couldn't draw the photo it was given.
    @Serializable
    @SerialName("failPhoto")
    data object FailPhoto : ShareImageEvent

    @Serializable
    @SerialName("shared")
    data object Shared : ShareImageEvent

    @Serializable
    @SerialName("saved")
    data object Saved : ShareImageEvent

    @Serializable
    @SerialName("dismiss")
    data object Dismiss : ShareImageEvent
}
