package com.quare.bibleplanner.windows.bridge.screen.preferences

import com.quare.bibleplanner.core.model.theme.ContrastType
import com.quare.bibleplanner.core.model.theme.Theme
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
internal sealed interface ThemeEvent {
    @Serializable
    @SerialName("select")
    data class Select(
        val theme: Theme,
    ) : ThemeEvent

    @Serializable
    @SerialName("selectContrast")
    data class SelectContrast(
        val contrast: ContrastType,
    ) : ThemeEvent

    @Serializable
    @SerialName("setCoverAnimations")
    data class SetCoverAnimations(
        val isOn: Boolean,
    ) : ThemeEvent

    @Serializable
    @SerialName("setSync")
    data class SetSync(
        val isOn: Boolean,
    ) : ThemeEvent

    @Serializable
    @SerialName("dismiss")
    data object Dismiss : ThemeEvent
}
