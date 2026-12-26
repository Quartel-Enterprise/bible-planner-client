package com.quare.bibleplanner.windows.bridge.screen.profile

import kotlinx.serialization.Serializable

// Why: name, email and photoUrl are null unless someone is logged in, and an account may have neither a name nor a photo.
@Serializable
internal data class AccountState(
    val status: AccountStatus,
    val name: String?,
    val email: String?,
    val photoUrl: String?,
)
