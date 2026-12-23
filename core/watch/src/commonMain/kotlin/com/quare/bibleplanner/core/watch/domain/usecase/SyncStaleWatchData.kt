package com.quare.bibleplanner.core.watch.domain.usecase

fun interface SyncStaleWatchData {
    suspend operator fun invoke()
}
