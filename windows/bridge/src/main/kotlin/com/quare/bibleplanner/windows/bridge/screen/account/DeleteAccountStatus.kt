package com.quare.bibleplanner.windows.bridge.screen.account

import kotlinx.serialization.Serializable

@Serializable
internal enum class DeleteAccountStatus {
    Asking,
    DeletingData,
    ClosingAccount,
    Deleted,
}
