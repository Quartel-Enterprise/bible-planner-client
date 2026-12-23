package com.quare.bibleplanner.core.user.domain.model

sealed interface SettledSession {
    data class SignedIn(
        val userId: String,
    ) : SettledSession

    // Why: only an end somebody asked for, on this device or in the server that refused the session.
    data object SignedOut : SettledSession

    // Why: nobody signed out. A saved session can also vanish from the storage, and the data still belongs to its account.
    data object Missing : SettledSession
}
