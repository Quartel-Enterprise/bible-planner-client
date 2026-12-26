package com.quare.bibleplanner.windows.bridge.screen.study

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

// Why: what a study says once. count is how many others are still being generated.
@Serializable
internal sealed interface StudyNotice {
    @Serializable
    @SerialName("offline")
    data object Offline : StudyNotice

    @Serializable
    @SerialName("limitReached")
    data object LimitReached : StudyNotice

    @Serializable
    @SerialName("wait")
    data class Wait(
        val count: Int,
    ) : StudyNotice
}
