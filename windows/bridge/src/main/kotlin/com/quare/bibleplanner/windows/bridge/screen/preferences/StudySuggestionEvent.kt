package com.quare.bibleplanner.windows.bridge.screen.preferences

import com.quare.bibleplanner.core.preferences.studysuggestion.domain.model.StudySuggestionMode
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
internal sealed interface StudySuggestionEvent {
    @Serializable
    @SerialName("setEnabled")
    data class SetEnabled(
        val isOn: Boolean,
    ) : StudySuggestionEvent

    @Serializable
    @SerialName("select")
    data class Select(
        val mode: StudySuggestionMode,
    ) : StudySuggestionEvent

    @Serializable
    @SerialName("setSync")
    data class SetSync(
        val isOn: Boolean,
    ) : StudySuggestionEvent

    @Serializable
    @SerialName("dismiss")
    data object Dismiss : StudySuggestionEvent
}
