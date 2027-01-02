package com.quare.bibleplanner.windows.bridge.screen.listening

import com.quare.bibleplanner.core.chapterlistening.domain.model.ListeningSleepTimerOption
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
internal sealed interface PlayerEvent {
    @Serializable
    @SerialName("playPause")
    data object PlayPause : PlayerEvent

    @Serializable
    @SerialName("previousVerse")
    data object PreviousVerse : PlayerEvent

    @Serializable
    @SerialName("nextVerse")
    data object NextVerse : PlayerEvent

    @Serializable
    @SerialName("previousChapter")
    data object PreviousChapter : PlayerEvent

    @Serializable
    @SerialName("nextChapter")
    data object NextChapter : PlayerEvent

    // Why: from 0 to 1, as the slider gives it.
    @Serializable
    @SerialName("seek")
    data class Seek(
        val fraction: Float,
    ) : PlayerEvent

    // Why: a key's skip, back when negative; isRepeat is a held key's.
    @Serializable
    @SerialName("skipBy")
    data class SkipBy(
        val seconds: Int,
        val isRepeat: Boolean,
    ) : PlayerEvent

    @Serializable
    @SerialName("setSpeed")
    data class SetSpeed(
        val speed: Float,
    ) : PlayerEvent

    @Serializable
    @SerialName("setSleepTimer")
    data class SetSleepTimer(
        val option: ListeningSleepTimerOption,
    ) : PlayerEvent

    @Serializable
    @SerialName("setAutoNext")
    data class SetAutoNext(
        val isOn: Boolean,
    ) : PlayerEvent

    @Serializable
    @SerialName("setWordHighlight")
    data class SetWordHighlight(
        val isOn: Boolean,
    ) : PlayerEvent

    // Why: what solves why the chapter can't play: signing in, or trying again.
    @Serializable
    @SerialName("solve")
    data object Solve : PlayerEvent

    @Serializable
    @SerialName("unlock")
    data object Unlock : PlayerEvent

    @Serializable
    @SerialName("back")
    data object Back : PlayerEvent
}
