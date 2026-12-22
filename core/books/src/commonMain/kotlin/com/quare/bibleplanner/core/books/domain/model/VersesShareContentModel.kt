package com.quare.bibleplanner.core.books.domain.model

data class VersesShareContentModel(
    val text: String,
    val reference: String,
    val versionAbbreviation: String,
) {
    val shareText: String
        get() = "$reference $versionAbbreviation\n$text"

    // Why: a phrase goes out as it was selected, with the reference of the verses it belongs to.
    fun withPhrase(phraseQuote: String?): VersesShareContentModel = copy(text = phraseQuote ?: text)
}
