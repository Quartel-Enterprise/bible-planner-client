package com.quare.bibleplanner.core.watch.domain.usecase

// Why: a sign-out from another device takes effect while the watch is on, not only when its session has to be renewed.
fun interface EndRevokedWatchSession {
    suspend operator fun invoke()
}
