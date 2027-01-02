package com.quare.bibleplanner.windows.bridge.screen.listening

import com.quare.bibleplanner.windows.bridge.screen.reader.ChapterLinkState
import kotlinx.serialization.Serializable

@Serializable
internal data class PlayerState(
    val session: ListeningSessionState?,
    val previous: ChapterLinkState?,
    val next: ChapterLinkState?,
    val speed: Float,
    val speeds: List<Float>,
    val sleepTimer: SleepTimerState,
    val isAutoNextOn: Boolean,
    val isWordHighlightOn: Boolean,
    val canSkip: Boolean,
    val skipKeys: List<SkipKeyState>,
)
