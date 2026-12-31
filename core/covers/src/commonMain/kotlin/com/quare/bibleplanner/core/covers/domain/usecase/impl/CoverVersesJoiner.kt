package com.quare.bibleplanner.core.covers.domain.usecase.impl

import com.quare.bibleplanner.core.covers.domain.model.CoverVerses

// Why: passages that touch or overlap read as one: Judges 6:36-38 and 6:39-40 are 6:36-40.
internal class CoverVersesJoiner {
    fun join(verses: List<CoverVerses>): List<CoverVerses> = verses
        .sortedWith(compareBy(CoverVerses::chapterNumber, CoverVerses::startVerse))
        .fold(emptyList()) { joined, next ->
            val last = joined.lastOrNull()
            if (last != null && last.chapterNumber == next.chapterNumber && next.startVerse <= last.endVerse + 1) {
                joined.dropLast(1) + last.copy(endVerse = maxOf(last.endVerse, next.endVerse))
            } else {
                joined + next
            }
        }
}
