package com.quare.bibleplanner.feature.legal.presentation.model

sealed interface LegalDocumentUiAction {
    // Why: a link of the text that leaves the app: a web page in the browser, an address in the mail app.
    data class OpenUrl(
        val url: String,
    ) : LegalDocumentUiAction

    // Why: the index in document.blocks of the section a link names, null for the top of the text.
    data class ScrollToSection(
        val blockIndex: Int?,
    ) : LegalDocumentUiAction
}
