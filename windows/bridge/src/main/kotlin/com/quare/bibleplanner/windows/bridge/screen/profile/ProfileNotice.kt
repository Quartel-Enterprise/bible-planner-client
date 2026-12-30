package com.quare.bibleplanner.windows.bridge.screen.profile

import kotlinx.serialization.Serializable

@Serializable
internal enum class ProfileNotice {
    NoProgressToDelete,
    LoginRequiresInternet,
    LogoutRequiresInternet,
    DeleteAccountRequiresInternet,
    UpToDate,
    UpdateCheckFailed,
}
