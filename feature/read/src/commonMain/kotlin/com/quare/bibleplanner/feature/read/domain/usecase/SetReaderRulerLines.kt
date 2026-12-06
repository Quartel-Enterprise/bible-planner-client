package com.quare.bibleplanner.feature.read.domain.usecase

fun interface SetReaderRulerLines {
    // Why: returns the line count it saved, within the bounds, so a caller tracks what was stored.
    suspend operator fun invoke(lines: Int): Int
}
