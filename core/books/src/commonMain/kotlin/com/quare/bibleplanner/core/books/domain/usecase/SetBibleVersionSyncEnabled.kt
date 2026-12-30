package com.quare.bibleplanner.core.books.domain.usecase

// Why: true only when the switch changed.
fun interface SetBibleVersionSyncEnabled {
    suspend operator fun invoke(isEnabled: Boolean): Boolean
}
