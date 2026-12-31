package com.quare.bibleplanner.windows.bridge.screen.bookdetails

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
internal sealed interface BookDetailsEvent {
    @Serializable
    @SerialName("toggleFavorite")
    data object ToggleFavorite : BookDetailsEvent

    @Serializable
    @SerialName("toggleSynopsis")
    data object ToggleSynopsis : BookDetailsEvent

    @Serializable
    @SerialName("toggleAllChapters")
    data object ToggleAllChapters : BookDetailsEvent

    @Serializable
    @SerialName("confirmUnmarkAll")
    data object ConfirmUnmarkAll : BookDetailsEvent

    @Serializable
    @SerialName("dismissUnmarkAll")
    data object DismissUnmarkAll : BookDetailsEvent

    @Serializable
    @SerialName("openChapter")
    data class OpenChapter(
        val chapterNumber: Int,
    ) : BookDetailsEvent

    @Serializable
    @SerialName("openCoverPassage")
    data class OpenCoverPassage(
        val reference: String,
    ) : BookDetailsEvent

    @Serializable
    @SerialName("endFinale")
    data object EndFinale : BookDetailsEvent

    @Serializable
    @SerialName("failCover")
    data object FailCover : BookDetailsEvent

    @Serializable
    @SerialName("replayFinale")
    data object ReplayFinale : BookDetailsEvent

    @Serializable
    @SerialName("back")
    data object Back : BookDetailsEvent
}
