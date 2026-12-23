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

    fun splitOrNull(query: String): ScriptureReferenceText? {
        val normalizedQuery = ScriptureReferenceNormalizer.normalizeText(query)
        val queryWithDigit = replaceOrdinalWord(normalizedQuery)
        if (!reference.matches(queryWithDigit)) return null
        // Why: names start with a digit ("1 João"), so an ordinal word gives way to it; other text stays as typed.
        val text = if (queryWithDigit == normalizedQuery) query.trim() else queryWithDigit
        val bookStart = text.indexOfFirst { it.isLetter() }
        val numbersStart = (bookStart until text.length).first { index -> text[index].isDigit() }
        return ScriptureReferenceText(
            bookText = text.take(numbersStart).trimEnd(' ', '.'),
            numbersText = text.drop(numbersStart),
        )
    }

    private fun replaceOrdinalWord(text: String): String = ordinalWords.entries.fold(text) { current, (digit, word) ->
        current.replace(
            regex = word,
            replacement = "$digit ",
        )
    }

    /*
     * Why: an indicator symbol may touch the name ("1ºJoão"), but a letter suffix ("1ra", "2da", "1er") needs the
     * space after it, or the first letters of a name would be taken for the suffix.
     */
    private val ordinalWords: Map<Int, Regex> = mapOf(
        1 to Regex("^(?:(?:primeir[oa]|primer[oa]?|first|1\\s*(?:st|er|ra|ro|[ao])|i)\\s+|1\\s*[ªº°]\\s*)"),
        2 to Regex("^(?:(?:segund[oa]|second|2\\s*(?:nd|da|do|[ao])|ii)\\s+|2\\s*[ªº°]\\s*)"),
        3 to Regex("^(?:(?:terceir[oa]|tercer[oa]?|third|3\\s*(?:rd|er|ra|ro|[ao])|iii)\\s+|3\\s*[ªº°]\\s*)"),
    )

    // Why: a trailing separator ("jo 3:", "gn 3:4-") is a reference still being typed, so it keeps its passages.
    private val reference = Regex(
        "^([1-3]\\s*)?([a-z][a-z.\\s]*?)\\.?\\s*(\\d{1,3})" +
            "(?:(?:\\s*[:.,]\\s*|\\s+)(\\d{1,3})(?:\\s*[-–—]\\s*(\\d{1,3}))?)?(?:\\s*[:.,\\-–—])?$",
    )
}
