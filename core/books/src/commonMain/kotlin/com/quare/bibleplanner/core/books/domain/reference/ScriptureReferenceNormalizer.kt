package com.quare.bibleplanner.core.books.domain.reference

internal object ScriptureReferenceNormalizer {
    private const val ACCENTED = "áàâãäéèêëíìîïóòôõöúùûüçñ"
    private const val PLAIN = "aaaaaeeeeiiiiooooouuuucn"

    private val whitespace = Regex("\\s+")

    fun normalizeText(text: String): String = text
        .trim()
        .lowercase()
        .map { char ->
            val index = ACCENTED.indexOf(char)
            if (index == -1) char else PLAIN[index]
        }.joinToString(separator = "")
        .replace(
            regex = whitespace,
            replacement = " ",
        )

    fun toBookKey(text: String): String = normalizeText(text).filter { it.isLetterOrDigit() }
}
