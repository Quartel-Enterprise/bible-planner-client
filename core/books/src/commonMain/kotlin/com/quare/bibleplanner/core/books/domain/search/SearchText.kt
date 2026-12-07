package com.quare.bibleplanner.core.books.domain.search

private const val ACCENTED_CHARS = "áàâãäéèêëíìîïóòôõöúùûüçñýÿ"
private const val PLAIN_CHARS = "aaaaaeeeeiiiiooooouuuucnyy"
private val combiningMarks = Regex("\\p{M}+")
private val separators = Regex("[^\\p{L}\\p{N}]+")
private val softC = Regex("c(?=[ei])")
private val silentH = Regex("(^|[^clns])h")

internal fun String.toSearchText(): String = toLowercaseWithoutAccents()
    .replace(
        regex = separators,
        replacement = " ",
    ).trim()

// Why: text typed or pasted as a letter plus a combining accent ("e" + "̂") drops the accent like "ê" does.
internal fun String.toLowercaseWithoutAccents(): String = lowercase()
    .replace(
        regex = combiningMarks,
        replacement = "",
    ).map { char ->
        val index = ACCENTED_CHARS.indexOf(char)
        if (index == -1) char else PLAIN_CHARS[index]
    }.joinToString(separator = "")

// Why: letters that sound alike in English, Portuguese and Spanish names count as one ("genezis" is "genesis").
internal fun String.toSoundKey(): String {
    val folded = replace(
        oldValue = "ph",
        newValue = "f",
    ).replace(
        oldValue = "th",
        newValue = "t",
    ).replace(
        regex = softC,
        replacement = "s",
    ).replace(
        // Why: "h" is silent except where it changes the letter before it, as in "ch", "lh", "nh" and "sh".
        regex = silentH,
        replacement = "\$1",
    )
    return CharArray(folded.length) { index ->
        when (val char = folded[index]) {
            'z' -> 's'
            'y' -> 'i'
            'k' -> 'c'
            'v' -> 'b'
            else -> char
        }
    }.concatToString()
}
