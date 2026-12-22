package com.quare.bibleplanner.core.legal.data.mapper

import com.quare.bibleplanner.core.utils.locale.Language

internal class LegalLanguageMapper {
    // Why: the languages in the site's file names, legal/privacy.pt.md, where Portuguese is not "pt-BR".
    fun map(language: Language): String = when (language) {
        Language.ENGLISH -> "en"
        Language.PORTUGUESE_BRAZIL -> "pt"
        Language.SPANISH -> "es"
    }
}
