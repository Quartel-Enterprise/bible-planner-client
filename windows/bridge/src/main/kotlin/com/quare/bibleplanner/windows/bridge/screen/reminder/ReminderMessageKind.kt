package com.quare.bibleplanner.windows.bridge.screen.reminder

import kotlinx.serialization.Serializable

@Serializable
internal enum class ReminderMessageKind {
    TODAY,
    KEEP_STREAK,
    CATCH_UP,
    COME_BACK,
}
