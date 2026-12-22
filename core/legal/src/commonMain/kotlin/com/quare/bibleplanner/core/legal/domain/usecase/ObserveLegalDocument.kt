package com.quare.bibleplanner.core.legal.domain.usecase

import com.quare.bibleplanner.core.legal.domain.model.LegalDocument
import com.quare.bibleplanner.core.model.legal.LegalPage
import com.quare.bibleplanner.core.utils.locale.Language
import kotlinx.coroutines.flow.Flow

// Why: the page in that language as the device holds it, null while it never downloaded it.
fun interface ObserveLegalDocument {
    operator fun invoke(
        page: LegalPage,
        language: Language,
    ): Flow<LegalDocument?>
}
