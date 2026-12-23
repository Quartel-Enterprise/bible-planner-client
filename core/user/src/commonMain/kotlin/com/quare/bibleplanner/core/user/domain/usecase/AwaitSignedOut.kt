package com.quare.bibleplanner.core.user.domain.usecase

// Why: a missing user id also means a session still loading or failing to refresh offline, and neither is a sign-out.
fun interface AwaitSignedOut {
    suspend operator fun invoke()
}
