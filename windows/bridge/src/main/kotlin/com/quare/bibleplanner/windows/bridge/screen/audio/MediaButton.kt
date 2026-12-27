package com.quare.bibleplanner.windows.bridge.screen.audio

import kotlinx.serialization.Serializable

// Why: the ones of the keyboard and of Windows' media controls.
@Serializable
internal enum class MediaButton {
    Play,
    Pause,
    Stop,
    Next,
    Previous,
    FastForward,
    Rewind,
}
