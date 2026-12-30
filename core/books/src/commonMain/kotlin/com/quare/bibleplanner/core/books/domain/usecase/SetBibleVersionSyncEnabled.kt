package com.quare.bibleplanner.core.books.domain.usecase

fun interface SetBibleVersionSyncEnabled {
    suspend operator fun invoke(isEnabled: Boolean)
}
