package com.quare.bibleplanner.domain.usecase

import com.quare.bibleplanner.core.covers.domain.usecase.RefreshCovers
import com.quare.bibleplanner.core.legal.domain.usecase.PrefetchLegalDocuments

// Why: grouped, so the use case that starts them stays within the parameters Koin's factoryOf takes.
internal data class ContentRefreshUseCases(
    val prefetchLegalDocuments: PrefetchLegalDocuments,
    val refreshCovers: RefreshCovers,
)
