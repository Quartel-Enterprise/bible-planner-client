package com.quare.bibleplanner.core.covers.domain.usecase.impl

import com.quare.bibleplanner.core.covers.domain.repository.CoverRepository
import com.quare.bibleplanner.core.covers.domain.usecase.ObserveCoversEnabled
import com.quare.bibleplanner.core.covers.domain.usecase.RefreshCovers
import kotlinx.coroutines.flow.collectLatest

internal class RefreshCoversUseCase(
    private val observeCoversEnabled: ObserveCoversEnabled,
    private val repository: CoverRepository,
) : RefreshCovers {
    override suspend fun invoke() {
        observeCoversEnabled().collectLatest { isEnabled -> if (isEnabled) repository.refresh() }
    }
}
