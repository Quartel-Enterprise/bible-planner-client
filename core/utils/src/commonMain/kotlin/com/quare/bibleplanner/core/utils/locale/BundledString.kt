package com.quare.bibleplanner.core.utils.locale

// Why: one compiled pattern for every BundledString, since each module builds one per string at first use.
private val placeholder = Regex("""%(\d+)\$[ds]""")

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

    fun get(
        language: Language,
        vararg arguments: Any,
    ): String = get(language).toFormattedText(arguments)

    fun read(): String = get(readAppLanguage())

    // Why: strings.xml marks its arguments by position (%1$s, %2$d), as Compose's getString(resource, args) fills them.
    fun read(vararg arguments: Any): String = get(
        language = readAppLanguage(),
        arguments = arguments,
    )
}

private fun String.toFormattedText(arguments: Array<out Any>): String = placeholder.replace(this) { match ->
    val position = match.groupValues[1].toIntOrNull() ?: 0
    arguments.getOrNull(position - 1)?.toString() ?: match.value
}
