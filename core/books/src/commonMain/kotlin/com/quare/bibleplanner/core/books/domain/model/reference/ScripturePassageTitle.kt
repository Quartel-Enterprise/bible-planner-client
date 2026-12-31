package com.quare.bibleplanner.core.books.domain.model.reference

fun ScripturePassage.toTitle(bookName: String): String = "$bookName ${toReference()}"

// Why: for a line that names the book once and then lists its passages ("Ruth 3:15–17 and 4:17–22").
fun ScripturePassage.toReference(): String {
    val verses = when {
        startVerse == null -> ""
        endVerse == null -> ":$startVerse"
        else -> ":$startVerse–$endVerse"
    }
    return "$chapterNumber$verses"
}
