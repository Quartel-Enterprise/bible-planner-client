package com.quare.bibleplanner.core.books.domain.reference

import com.quare.bibleplanner.core.books.domain.search.toLowercaseWithoutAccents

internal object ScriptureReferenceNormalizer {
    private val whitespace = Regex("\\s+")

    // Why: unlike the book search text, a reference keeps its ":", "." and "," to tell the chapter from the verse.
    fun normalizeText(text: String): String = text
        .trim()
        .toLowercaseWithoutAccents()
        .replace(
            regex = whitespace,
            replacement = " ",
        )

    fun toBookKey(text: String): String = normalizeText(text).filter { it.isLetterOrDigit() }
}
