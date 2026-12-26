package com.quare.bibleplanner.windows.bridge.screen.preferences

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
internal sealed interface LanguageEvent {
    @Serializable
    @SerialName("select")
    data class Select(
        val locale: String,
    ) : LanguageEvent

    @Serializable
    @SerialName("setSync")
    data class SetSync(
        val isOn: Boolean,
    ) : LanguageEvent

    @Serializable
    @SerialName("dismiss")
    data object Dismiss : LanguageEvent
}
