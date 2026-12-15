package com.quare.bibleplanner.core.user.domain.usecase

// Why: at launch the saved session loads after the first screen; a decision on who is signed in waits for it.
fun interface AwaitSessionRestored {
    suspend operator fun invoke()
}
