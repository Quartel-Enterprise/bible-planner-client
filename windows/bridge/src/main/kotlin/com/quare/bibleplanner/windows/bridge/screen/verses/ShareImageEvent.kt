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
    @SerialName("shared")
    data object Shared : ShareImageEvent

    @Serializable
    @SerialName("saved")
    data object Saved : ShareImageEvent

    @Serializable
    @SerialName("dismiss")
    data object Dismiss : ShareImageEvent
}
