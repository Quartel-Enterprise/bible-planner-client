package com.quare.bibleplanner.windows.bridge.screen.listening

import com.quare.bibleplanner.core.chapterlistening.domain.model.ListeningSleepTimerOption
import kotlinx.serialization.Serializable

// Why: remaining is null when nothing counts down.
@Serializable
internal data class SleepTimerState(
    val option: ListeningSleepTimerOption,
    val remaining: String?,
)
