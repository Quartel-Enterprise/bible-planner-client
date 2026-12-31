package com.quare.bibleplanner.core.covers.domain.usecase

// Why: called at the app's start, so the covers are on the device before a screen asks for them.
fun interface RefreshCovers {
    suspend operator fun invoke()
}
