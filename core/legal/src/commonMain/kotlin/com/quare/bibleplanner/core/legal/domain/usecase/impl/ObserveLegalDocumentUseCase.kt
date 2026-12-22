package com.quare.bibleplanner.core.legal.domain.usecase.impl

import com.quare.bibleplanner.core.legal.domain.model.LegalDocument
import com.quare.bibleplanner.core.legal.domain.repository.LegalRepository
import com.quare.bibleplanner.core.legal.domain.usecase.ObserveLegalDocument
import com.quare.bibleplanner.core.model.legal.LegalPage
import com.quare.bibleplanner.core.utils.locale.Language
import kotlinx.coroutines.flow.Flow

internal class ObserveLegalDocumentUseCase(
    private val repository: LegalRepository,
) : ObserveLegalDocument {
    override fun invoke(
        page: LegalPage,
        language: Language,
    ): Flow<LegalDocument?> = repository.observeDocument(
        page = page,
        language = language,
    )
}
