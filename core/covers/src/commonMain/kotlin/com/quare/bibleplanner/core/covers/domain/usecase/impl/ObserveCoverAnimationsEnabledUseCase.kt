package com.quare.bibleplanner.core.covers.domain.usecase.impl

import com.quare.bibleplanner.core.covers.domain.repository.CoverSettingsRepository
import com.quare.bibleplanner.core.covers.domain.usecase.ObserveCoverAnimationsEnabled
import kotlinx.coroutines.flow.Flow

internal class ObserveCoverAnimationsEnabledUseCase(
    private val repository: CoverSettingsRepository,
) : ObserveCoverAnimationsEnabled {
    override fun invoke(): Flow<Boolean> = repository.observeAnimationsEnabled()
}
