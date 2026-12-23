package com.quare.bibleplanner.core.watch.domain.usecase

fun interface ClearWatchData {
    suspend operator fun invoke()
}
