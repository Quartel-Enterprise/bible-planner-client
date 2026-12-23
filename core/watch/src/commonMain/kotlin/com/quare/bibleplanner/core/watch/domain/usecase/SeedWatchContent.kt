package com.quare.bibleplanner.core.watch.domain.usecase

// Why: returns once the book rows exist, so what the server sends has a row to land on.
fun interface SeedWatchContent {
    suspend operator fun invoke()
}
