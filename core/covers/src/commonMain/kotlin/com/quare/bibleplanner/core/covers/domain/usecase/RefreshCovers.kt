package com.quare.bibleplanner.core.covers.domain.usecase

// Why: called at the app's start. It never returns, since the flag may be turned on while the app is open.
fun interface RefreshCovers {
    suspend operator fun invoke()
}
