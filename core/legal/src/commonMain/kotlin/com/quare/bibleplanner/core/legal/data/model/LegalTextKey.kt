package com.quare.bibleplanner.core.legal.data.model

import com.quare.bibleplanner.core.model.legal.LegalPage

internal data class LegalTextKey(
    val page: LegalPage,
    // Why: the language as the site names it, "en", "pt" or "es".
    val languageCode: String,
)
