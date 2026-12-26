package com.quare.bibleplanner.windows.bridge.screen.signin

import kotlinx.serialization.Serializable

// Why: Unsynced asks whether to sign out without the changes that couldn't be sent.
@Serializable
internal enum class LogoutStatus {
    Asking,
    Syncing,
    EndingSession,
    Unsynced,
}
