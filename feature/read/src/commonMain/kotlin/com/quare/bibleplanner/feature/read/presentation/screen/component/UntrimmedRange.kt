package com.quare.bibleplanner.feature.read.presentation.screen.component

// Why: the player's range counts from the trimmed verse text, and the reader shows it untrimmed.
fun IntRange.toUntrimmed(text: String): IntRange {
    val leadingSpaces = text.length - text.trimStart().length
    return first + leadingSpaces..last + leadingSpaces
}
