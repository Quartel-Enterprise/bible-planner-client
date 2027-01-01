package com.quare.bibleplanner.core.covers.domain.usecase.impl

import com.quare.bibleplanner.core.covers.domain.repository.CoverRepository
import com.quare.bibleplanner.core.covers.domain.usecase.RefreshCovers

internal class RefreshCoversUseCase(
    private val repository: CoverRepository,
) : RefreshCovers {
    override suspend fun invoke() {
        repository.refresh()
    }
}
