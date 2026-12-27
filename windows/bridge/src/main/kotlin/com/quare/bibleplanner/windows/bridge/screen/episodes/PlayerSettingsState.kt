package com.quare.bibleplanner.windows.bridge.screen.episodes

import com.quare.bibleplanner.core.chapterlistening.domain.model.ListeningSleepTimerOption
import kotlinx.serialization.Serializable

// Why: the languages by their tag, such as "pt-BR".
@Serializable
internal data class PlayerSettingsState(
    val areSubtitlesOn: Boolean,
    val areSpeakerNamesOn: Boolean,
    val isAutoPlayOn: Boolean,
    val language: String,
    val languages: List<String>,
    val speed: Float,
    val speeds: List<Float>,
    val sleepTimer: ListeningSleepTimerOption,
    val sleepTimerOptions: List<ListeningSleepTimerOption>,
)
