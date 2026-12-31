package com.quare.bibleplanner.core.covers.domain.usecase.impl

import com.quare.bibleplanner.core.covers.domain.repository.CoverSettingsRepository
import com.quare.bibleplanner.core.covers.domain.usecase.SetCoverAnimationsEnabled

internal class SetCoverAnimationsEnabledUseCase(
    private val repository: CoverSettingsRepository,
) : SetCoverAnimationsEnabled {
    override suspend fun invoke(isEnabled: Boolean) {
        repository.setAnimationsEnabled(isEnabled)
    }
}
