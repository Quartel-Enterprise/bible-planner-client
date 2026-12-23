package com.quare.bibleplanner.core.books.domain.usecase

// Why: true only when this device's version or the account's changed, since picking the same one is not a change.
fun interface SetSelectedVersion {
    suspend operator fun invoke(versionId: String): Boolean
}
