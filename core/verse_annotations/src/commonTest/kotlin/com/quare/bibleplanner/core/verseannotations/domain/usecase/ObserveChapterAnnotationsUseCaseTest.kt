package com.quare.bibleplanner.core.verseannotations.domain.usecase

import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.model.book.ChapterRef
import com.quare.bibleplanner.core.verseannotations.domain.model.HighlightColor
import com.quare.bibleplanner.core.verseannotations.domain.model.PresetHighlightColor
import com.quare.bibleplanner.core.verseannotations.domain.model.VerseHighlight
import com.quare.bibleplanner.core.verseannotations.domain.model.VerseHighlightRange
import com.quare.bibleplanner.core.verseannotations.domain.model.VerseNote
import com.quare.bibleplanner.core.verseannotations.domain.model.VersePhraseHighlights
import com.quare.bibleplanner.core.verseannotations.domain.model.VerseRef
import com.quare.bibleplanner.core.verseannotations.domain.usecase.impl.ObserveChapterAnnotationsUseCase
import com.quare.bibleplanner.core.verseannotations.fake.FakeSavedVerseRepository
import com.quare.bibleplanner.core.verseannotations.fake.FakeVerseHighlightRangeRepository
import com.quare.bibleplanner.core.verseannotations.fake.FakeVerseHighlightRepository
import com.quare.bibleplanner.core.verseannotations.fake.FakeVerseNoteRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

internal class ObserveChapterAnnotationsUseCaseTest {
    private val testChapter = ChapterRef(
        bibleVersionId = "ACF",
        bookId = BookId.GEN,
        chapterNumber = 3,
    )
    private val yellow = HighlightColor.Preset(PresetHighlightColor.YELLOW)
    private val green = HighlightColor.Preset(PresetHighlightColor.GREEN)
    private lateinit var useCase: ObserveChapterAnnotationsUseCase

    @Test
    fun `GIVEN a chapter with annotations WHEN observing it THEN merges its highlights saved verses and notes`() =
        runTest {
            // Given
            prepareScenario()

            // When
            val annotations = useCase(
                chapter = testChapter,
            ).first()

            // Then
            assertEquals(
                expected = mapOf(1 to yellow),
                actual = annotations.highlightColorByVerse,
            )
            assertEquals(
                expected = setOf(2),
                actual = annotations.savedVerseNumbers,
            )
            assertEquals(
                expected = mapOf(4 to "note-1", 5 to "note-1"),
                actual = annotations.noteIdByVerse,
            )
            assertEquals(
                expected = mapOf("note-1" to listOf(4, 5)),
                actual = annotations.noteVerseNumbersById,
            )
        }

    @Test
    fun `GIVEN annotations in a chapter WHEN observing another chapter THEN ignores them`() = runTest {
        // Given
        prepareScenario()

        // When
        val annotations = useCase(testChapter.copy(chapterNumber = 4)).first()

        // Then
        assertEquals(
            expected = emptyMap(),
            actual = annotations.highlightColorByVerse,
        )
        assertEquals(
            expected = emptySet(),
            actual = annotations.savedVerseNumbers,
        )
        assertEquals(
            expected = emptyMap(),
            actual = annotations.noteIdByVerse,
        )
    }

    @Test
    fun `GIVEN annotations in a version WHEN observing the chapter in another version THEN leaves them out`() =
        runTest {
            // Given
            prepareScenario()

            // When
            val annotations = useCase(testChapter.copy(bibleVersionId = "WEB")).first()

            // Then
            assertEquals(
                expected = emptyMap(),
                actual = annotations.highlightColorByVerse,
            )
            assertEquals(
                expected = emptySet(),
                actual = annotations.savedVerseNumbers,
            )
            assertEquals(
                expected = emptyMap(),
                actual = annotations.noteIdByVerse,
            )
        }

    @Test
    fun `GIVEN verses with ranges WHEN observing the chapter THEN gives the ranges of the verses that have any`() =
        runTest {
            // Given
            val range = VerseHighlightRange(
                ref = verseRef(1),
                startOffset = 0,
                endOffset = 4,
                color = green,
                quote = "Deus",
                updatedAtEpochMillis = 0L,
            )
            prepareScenario(
                initialPhrases = listOf(
                    phrases(
                        verseNumber = 1,
                        ranges = listOf(range),
                    ),
                    phrases(
                        verseNumber = 7,
                        displacedColor = green,
                    ),
                ),
            )

            // When
            val annotations = useCase(testChapter).first()

            // Then
            assertEquals(
                expected = mapOf(1 to listOf(range)),
                actual = annotations.highlightRangesByVerse,
            )
        }

    @Test
    fun `GIVEN displaced ranges WHEN observing the chapter THEN colors their verses unless they have their own`() =
        runTest {
            // Given
            prepareScenario(
                initialPhrases = listOf(1, 7).map { verseNumber ->
                    phrases(
                        verseNumber = verseNumber,
                        displacedColor = green,
                    )
                },
            )

            // When
            val annotations = useCase(testChapter).first()

            // Then
            assertEquals(
                expected = mapOf(
                    1 to yellow,
                    7 to green,
                ),
                actual = annotations.highlightColorByVerse,
            )
        }

    @Test
    fun `GIVEN typed and handwritten notes WHEN observing the chapter THEN tells which have a drawing`() = runTest {
        // Given
        prepareScenario(
            initialNotes = listOf(
                note(
                    id = "typed",
                    verseNumbers = listOf(4),
                ),
                note(
                    id = "handwritten",
                    verseNumbers = listOf(5),
                    drawingUpdatedAt = 10L,
                ),
            ),
        )

        // When
        val annotations = useCase(testChapter).first()

        // Then
        assertEquals(
            expected = setOf("handwritten"),
            actual = annotations.handwrittenNoteIds,
        )
    }

    private fun phrases(
        verseNumber: Int,
        ranges: List<VerseHighlightRange> = emptyList(),
        displacedColor: HighlightColor? = null,
    ): VersePhraseHighlights = VersePhraseHighlights(
        ref = verseRef(verseNumber),
        ranges = ranges,
        displacedHighlight = displacedColor?.let { color ->
            VerseHighlight(
                ref = verseRef(verseNumber),
                color = color,
                updatedAtEpochMillis = 0L,
            )
        },
    )

    private fun verseRef(verseNumber: Int): VerseRef = VerseRef(
        chapter = testChapter,
        verseNumber = verseNumber,
    )

    private fun note(
        id: String,
        verseNumbers: List<Int>,
        drawingUpdatedAt: Long? = null,
    ): VerseNote = VerseNote(
        id = id,
        chapter = testChapter,
        verseNumbers = verseNumbers,
        text = "Reflexao",
        drawingUpdatedAtEpochMillis = drawingUpdatedAt,
        createdAtEpochMillis = 0L,
        updatedAtEpochMillis = 0L,
    )

    private fun prepareScenario(
        initialPhrases: List<VersePhraseHighlights> = emptyList(),
        initialNotes: List<VerseNote> = listOf(
            note(
                id = "note-1",
                verseNumbers = listOf(4, 5),
            ),
        ),
    ) {
        useCase = ObserveChapterAnnotationsUseCase(
            verseHighlightRepository = FakeVerseHighlightRepository(
                initialColors = mapOf(verseRef(1) to yellow),
            ),
            verseHighlightRangeRepository = FakeVerseHighlightRangeRepository(initialPhrases = initialPhrases),
            savedVerseRepository = FakeSavedVerseRepository(initialSavedRefs = setOf(verseRef(2))),
            verseNoteRepository = FakeVerseNoteRepository(
                initialNotes = initialNotes,
            ),
        )
    }
}
