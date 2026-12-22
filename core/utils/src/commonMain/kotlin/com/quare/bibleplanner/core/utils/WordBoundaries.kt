package com.quare.bibleplanner.core.utils

private const val WORD_JOINERS = "'’-"

// Why: every offset here is a UTF-16 code unit, as String indexes, and every range's last index is inclusive.
fun String.isWordStart(index: Int): Boolean = index in indices &&
    this[index].isLetterOrDigit() &&
    (index == 0 || !this[index - 1].isLetterOrDigit())

// Why: the end is exclusive and never past the limit, which cuts a word where the next spoken one starts.
fun String.findWordEnd(
    start: Int,
    limit: Int,
): Int {
    var end = start
    while (end < limit && (this[end].isLetterOrDigit() || this[end] in WORD_JOINERS)) end++
    // Why: a joiner at the end is a closing quote or a dash, not part of the word.
    while (end > start && this[end - 1] in WORD_JOINERS) end--
    return end
}

fun String.findWords(): List<IntRange> = buildList {
    var index = 0
    while (index < length) {
        if (this@findWords[index].isLetterOrDigit()) {
            val end = findWordEnd(
                start = index,
                limit = length,
            )
            add(index until end)
            index = end
        } else {
            index++
        }
    }
}

// Why: a selection that starts or ends in the middle of a word takes the whole word; null when it reaches none.
fun String.findWholeWords(
    start: Int,
    end: Int,
): IntRange? {
    val touched = findWords().filter { word -> word.first < end && word.last >= start }
    return touched.firstOrNull()?.let { first -> first.first..touched.last().last }
}

fun String.hasWord(): Boolean = any(Char::isLetterOrDigit)
