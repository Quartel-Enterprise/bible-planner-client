package com.quare.bibleplanner.core.watch.domain.usecase

// Why: suspends forever; launch it in an app-scoped coroutine, once the book rows exist.
fun interface KeepWatchSynced {
    suspend operator fun invoke()
}
