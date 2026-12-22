package com.quare.bibleplanner.core.legal.domain.model

import com.quare.bibleplanner.core.model.legal.LegalPage

sealed interface LegalLink {
    // Why: an https or mailto address, which the platform opens.
    data class External(
        val url: String,
    ) : LegalLink

    // Why: a section of the text being read, which it scrolls to.
    data class Section(
        val anchor: String,
    ) : LegalLink

    // Why: the other legal text, or a section of one, which opens in the app.
    data class Page(
        val page: LegalPage,
        val anchor: String?,
    ) : LegalLink
}
