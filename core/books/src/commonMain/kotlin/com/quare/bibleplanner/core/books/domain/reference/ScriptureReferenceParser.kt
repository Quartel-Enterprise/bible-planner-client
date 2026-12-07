package com.quare.bibleplanner.core.books.domain.reference

internal object ScriptureReferenceParser {
    fun parse(query: String): ParsedScriptureReference? {
        val text = replaceOrdinalWord(ScriptureReferenceNormalizer.normalizeText(query))
        val match = reference.matchEntire(text) ?: return null
        val (ordinalText, bookText, chapterText, startVerseText, endVerseText) = match.destructured
        val ordinal = ordinalText.trim().toIntOrNull()
        val startVerse = startVerseText.toIntOrNull()
        val endVerse = endVerseText.toIntOrNull()?.takeIf { startVerse != null && it > startVerse }
        return ParsedScriptureReference(
            bookKey = ordinal?.toString().orEmpty() + ScriptureReferenceNormalizer.toBookKey(bookText),
            ordinal = ordinal,
            chapterNumber = chapterText.toInt(),
            startVerse = startVerse,
            endVerse = endVerse,
        )
    }

    private fun replaceOrdinalWord(text: String): String = ordinalWords.entries.fold(text) { current, (digit, word) ->
        current.replace(
            regex = word,
            replacement = "$digit ",
        )
    }

    private val ordinalWords: Map<Int, Regex> = mapOf(
        1 to Regex("^(?:primeir[oa]|primer[oa]?|first|1st|1\\s*[aoªº°]|i)\\s+"),
        2 to Regex("^(?:segund[oa]|second|2nd|2\\s*[aoªº°]|ii)\\s+"),
        3 to Regex("^(?:terceir[oa]|tercer[oa]?|third|3rd|3\\s*[aoªº°]|iii)\\s+"),
    )

    private val reference = Regex(
        "^([1-3]\\s*)?([a-z][a-z.\\s]*?)\\.?\\s*(\\d{1,3})" +
            "(?:(?:\\s*[:.,]\\s*|\\s+)(\\d{1,3})(?:\\s*[-–—]\\s*(\\d{1,3}))?)?$",
    )
}
