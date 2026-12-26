package com.quare.bibleplanner.windows.bridge.screen.study

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
internal sealed interface ChapterStudyEvent {
    @Serializable
    @SerialName("generate")
    data object Generate : ChapterStudyEvent

    @Serializable
    @SerialName("retry")
    data object Retry : ChapterStudyEvent

    @Serializable
    @SerialName("askAi")
    data object AskAi : ChapterStudyEvent

    // Why: a section and a reference go by their place in the study's lists.
    @Serializable
    @SerialName("openSection")
    data class OpenSection(
        val index: Int,
    ) : ChapterStudyEvent

    @Serializable
    @SerialName("openReference")
    data class OpenReference(
        val index: Int,
    ) : ChapterStudyEvent

    @Serializable
    @SerialName("shareKeyVerse")
    data object ShareKeyVerse : ChapterStudyEvent

    @Serializable
    @SerialName("back")
    data object Back : ChapterStudyEvent
}
