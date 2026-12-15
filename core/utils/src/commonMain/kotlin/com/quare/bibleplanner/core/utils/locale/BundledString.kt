package com.quare.bibleplanner.core.utils.locale

/*
 * Why: a text the shared code reads in the app's language, generated from a module's strings.xml by the
 * bundledStrings plugin, in place of a Compose StringResource. See docs/architecture/data-sources.md.
 */
class BundledString(
    private val english: String,
    private val portugueseBrazil: String,
    private val spanish: String,
) {
    fun get(language: Language): String = when (language) {
        Language.ENGLISH -> english
        Language.PORTUGUESE_BRAZIL -> portugueseBrazil
        Language.SPANISH -> spanish
    }

    fun read(): String = get(readAppLanguage())
}
