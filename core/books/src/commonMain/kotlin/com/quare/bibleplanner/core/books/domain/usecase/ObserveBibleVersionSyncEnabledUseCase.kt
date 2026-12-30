package com.quare.bibleplanner.core.books.domain.usecase

import com.quare.bibleplanner.core.books.domain.repository.BibleRepository
import kotlinx.coroutines.flow.Flow

internal class ObserveBibleVersionSyncEnabledUseCase(
    private val bibleRepository: BibleRepository,
) : ObserveBibleVersionSyncEnabled {
    override fun invoke(): Flow<Boolean> = bibleRepository.observeSyncEnabled()
}
