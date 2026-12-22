package com.quare.bibleplanner.core.legal.domain.usecase

import com.quare.bibleplanner.core.model.legal.LegalPage
import com.quare.bibleplanner.core.utils.locale.Language

/*
 * Why: brings the page's text in that language up to date, asking the site at most once a day; fails offline when the
 * saved text is older than that, or when there is none.
 */
fun interface RefreshLegalDocument {
    suspend operator fun invoke(
        page: LegalPage,
        language: Language,
    ): Result<Unit>
}
