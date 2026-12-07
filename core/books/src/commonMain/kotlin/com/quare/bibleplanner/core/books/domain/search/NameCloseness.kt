package com.quare.bibleplanner.core.books.domain.search

internal class NameCloseness(
    val edits: Int,
    val dropsTypedLetters: Boolean,
    val isPrefix: Boolean,
    val lengthGap: Int,
) : Comparable<NameCloseness> {
    /*
     * Why: ties on edits go to the name that keeps every typed letter ("jao" means João more likely than Jó), then
     * to a whole name over its beginning, then to the name nearest in length.
     */
    override fun compareTo(other: NameCloseness): Int = compareValuesBy(
        this,
        other,
        NameCloseness::edits,
        NameCloseness::dropsTypedLetters,
        NameCloseness::isPrefix,
        NameCloseness::lengthGap,
    )
}
