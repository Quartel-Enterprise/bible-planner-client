package com.quare.bibleplanner.core.legal.domain.usecase.impl

import com.quare.bibleplanner.core.legal.domain.repository.LegalRepository
import com.quare.bibleplanner.core.legal.domain.usecase.RefreshLegalDocument
import com.quare.bibleplanner.core.model.legal.LegalPage
import com.quare.bibleplanner.core.utils.locale.Language

internal class RefreshLegalDocumentUseCase(
    private val repository: LegalRepository,
) : RefreshLegalDocument {
    override suspend fun invoke(
        page: LegalPage,
        language: Language,
    ): Result<Unit> = repository.refreshDocument(
        page = page,
        language = language,
    )
}
