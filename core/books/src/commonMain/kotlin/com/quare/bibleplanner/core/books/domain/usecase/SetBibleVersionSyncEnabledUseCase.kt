package com.quare.bibleplanner.core.books.domain.usecase

import com.quare.bibleplanner.core.books.domain.repository.BibleRepository

internal class SetBibleVersionSyncEnabledUseCase(
    private val bibleRepository: BibleRepository,
) : SetBibleVersionSyncEnabled {
    override suspend fun invoke(isEnabled: Boolean) {
        bibleRepository.setSyncEnabled(isEnabled)
    }
}
