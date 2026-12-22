package com.quare.bibleplanner.core.verseannotations.domain.model

import com.quare.bibleplanner.core.model.book.ChapterRef

data class AnnotatedPassage(
    val chapter: ChapterRef,
    val verseNumbers: List<Int>,
    val highlightColor: HighlightColor?,
    val highlightRanges: List<VerseHighlightRange>,
    val isSaved: Boolean,
    val note: VerseNote?,
    val updatedAtEpochMillis: Long,
) {
    val refs: List<VerseRef>
        get() = verseNumbers.map { verseNumber ->
            VerseRef(
                chapter = chapter,
                verseNumber = verseNumber,
            )
        }

    // Why: a passage may have only phrases highlighted, each in its own colour, with no colour of the whole verse.
    val allHighlightColors: List<HighlightColor>
        get() = (listOfNotNull(highlightColor) + highlightRanges.map(VerseHighlightRange::color))
            .distinctBy(HighlightColor::key)
}
