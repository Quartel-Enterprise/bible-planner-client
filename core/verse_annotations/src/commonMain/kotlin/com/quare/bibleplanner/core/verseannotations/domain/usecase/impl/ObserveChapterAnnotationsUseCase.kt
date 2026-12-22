package com.quare.bibleplanner.core.verseannotations.domain.usecase.impl

import com.quare.bibleplanner.core.model.book.ChapterRef
import com.quare.bibleplanner.core.verseannotations.domain.model.ChapterAnnotations
import com.quare.bibleplanner.core.verseannotations.domain.model.HighlightColor
import com.quare.bibleplanner.core.verseannotations.domain.model.VersePhraseHighlights
import com.quare.bibleplanner.core.verseannotations.domain.repository.SavedVerseRepository
import com.quare.bibleplanner.core.verseannotations.domain.repository.VerseHighlightRangeRepository
import com.quare.bibleplanner.core.verseannotations.domain.repository.VerseHighlightRepository
import com.quare.bibleplanner.core.verseannotations.domain.repository.VerseNoteRepository
import com.quare.bibleplanner.core.verseannotations.domain.usecase.ObserveChapterAnnotations
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

internal class ObserveChapterAnnotationsUseCase(
    private val verseHighlightRepository: VerseHighlightRepository,
    private val verseHighlightRangeRepository: VerseHighlightRangeRepository,
    private val savedVerseRepository: SavedVerseRepository,
    private val verseNoteRepository: VerseNoteRepository,
) : ObserveChapterAnnotations {
    override fun invoke(chapter: ChapterRef): Flow<ChapterAnnotations> = combine(
        verseHighlightRepository.observeChapterHighlights(chapter),
        verseHighlightRangeRepository.observeChapterPhrases(chapter),
        savedVerseRepository.observeChapterSavedVerses(chapter),
        verseNoteRepository.observeChapterNotes(chapter),
    ) { highlights, phrases, savedVerses, notes ->
        ChapterAnnotations(
            // Why: the verse's own colour wins over the one of a range its text no longer holds.
            highlightColorByVerse = getDisplacedColors(phrases) + highlights,
            highlightRangesByVerse = phrases
                .filter { it.ranges.isNotEmpty() }
                .associate { it.ref.verseNumber to it.ranges },
            savedVerseNumbers = savedVerses,
            noteIdByVerse = notes.flatMap { note -> note.verseNumbers.map { it to note.id } }.toMap(),
            noteVerseNumbersById = notes.associate { note -> note.id to note.verseNumbers.sorted() },
            handwrittenNoteIds = notes.filter { it.hasDrawing }.map { it.id }.toSet(),
        )
    }

    private fun getDisplacedColors(phrases: List<VersePhraseHighlights>): Map<Int, HighlightColor> = phrases
        .mapNotNull(VersePhraseHighlights::displacedHighlight)
        .associate { highlight -> highlight.ref.verseNumber to highlight.color }
}
