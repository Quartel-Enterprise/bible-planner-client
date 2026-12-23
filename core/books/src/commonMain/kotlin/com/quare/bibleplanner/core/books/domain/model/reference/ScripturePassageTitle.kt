package com.quare.bibleplanner.core.books.domain.model.reference

fun ScripturePassage.toTitle(bookName: String): String {
    val verses = when {
        startVerse == null -> ""
        endVerse == null -> ":$startVerse"
        else -> ":$startVerse–$endVerse"
    }
    return "$bookName $chapterNumber$verses"
}
