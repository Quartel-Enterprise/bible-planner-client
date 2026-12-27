package com.quare.bibleplanner.windows.bridge.screen.releasenotes

import com.quare.bibleplanner.feature.releasenotes.presentation.model.ReleaseNotesTab
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
internal sealed interface ReleaseNotesEvent {
    @Serializable
    @SerialName("selectTab")
    data class SelectTab(
        val tab: ReleaseNotesTab,
    ) : ReleaseNotesEvent

    @Serializable
    @SerialName("openRelease")
    data class OpenRelease(
        val version: String,
    ) : ReleaseNotesEvent

    @Serializable
    @SerialName("openAll")
    data object OpenAll : ReleaseNotesEvent

    @Serializable
    @SerialName("back")
    data object Back : ReleaseNotesEvent
}
