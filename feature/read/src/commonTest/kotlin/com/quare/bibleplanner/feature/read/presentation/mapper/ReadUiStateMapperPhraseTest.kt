package com.quare.bibleplanner.feature.read.presentation.mapper

import com.quare.bibleplanner.core.model.book.ChapterRef
import com.quare.bibleplanner.core.model.plan.PlanDayLocationModel
import com.quare.bibleplanner.core.model.plan.ReadingPlanType
import com.quare.bibleplanner.core.verseannotations.domain.model.PhraseFragment
import com.quare.bibleplanner.core.verseannotations.domain.model.VersePosition
import com.quare.bibleplanner.core.verseannotations.domain.model.VerseRef
import com.quare.bibleplanner.core.verseannotations.domain.model.VerseSelection
import com.quare.bibleplanner.feature.read.fixture.readChapter
import com.quare.bibleplanner.feature.read.fixture.readUiState
import com.quare.bibleplanner.feature.read.presentation.model.PhraseHighlightNoticeUiModel
import com.quare.bibleplanner.feature.read.presentation.model.PhrasePromptsUiModel
import com.quare.bibleplanner.feature.read.presentation.model.PhraseSelectionUiModel
import com.quare.bibleplanner.feature.read.presentation.model.ReadContentUiState
import com.quare.bibleplanner.feature.read.presentation.model.ReadDataUiModel
import com.quare.bibleplanner.feature.read.presentation.model.ReadUiState
import com.quare.bibleplanner.feature.read.presentation.model.VersePhraseSpanUiModel
import com.quare.bibleplanner.feature.read.presentation.model.VerseUiModel
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

internal class ReadUiStateMapperPhraseTest {
    private val mapper = ReadUiStateMapper()
    private val sampleState = readUiState("en-US")
    private val firstChapter = readChapter(
        chapterNumber = 1,
        verseCount = 3,
    )
    private val secondChapter = readChapter(
        chapterNumber = 2,
        verseCount = 3,
    )
    private val hintPrompts = PhrasePromptsUiModel(
        highlightNotice = null,
        isHintShowable = true,
    )

    @Test
    fun `GIVEN a phrase over two verses WHEN mapping THEN each verse gets its span and none is selected`() {
        // Given
        val selection = phraseSelection(secondChapter.chapter)

        // When
        val state = map(selection)

        // Then
        val spans = state.getVerses().map(VerseUiModel::selectedPhrase)
        assertEquals(
            expected = listOf(
                null,
                null,
                null,
                null,
                VersePhraseSpanUiModel(
                    start = 6,
                    endExclusive = 7,
                ),
                VersePhraseSpanUiModel(
                    start = 0,
                    endExclusive = 5,
                ),
            ),
            actual = spans,
        )
        assertTrue(state.getVerses().none(VerseUiModel::isSelected))
    }

    @Test
    fun `GIVEN a phrase over two verses WHEN mapping THEN gives where its two handles go and its words`() {
        // Given
        val selection = phraseSelection(secondChapter.chapter)

        // When
        val state = map(selection)

        // Then
        assertEquals(
            expected = PhraseSelectionUiModel(
                chapter = secondChapter.chapter,
                start = VersePosition(
                    verseNumber = 2,
                    offset = 6,
                ),
                end = VersePosition(
                    verseNumber = 3,
                    offset = 5,
                ),
                quote = "2 Verse",
            ),
            actual = state.phraseSelection,
        )
    }

    @Test
    fun `GIVEN whole verses selected WHEN mapping THEN there is no phrase`() {
        // Given
        val selection = VerseSelection(
            chapter = firstChapter.chapter,
            verseNumbers = listOf(1, 2),
            phrase = emptyList(),
        )

        // When
        val state = map(selection)

        // Then
        assertNull(state.phraseSelection)
        assertTrue(state.getVerses().all { verse -> verse.selectedPhrase == null })
        assertEquals(
            expected = 2,
            actual = state.getVerses().count(VerseUiModel::isSelected),
        )
    }

    @Test
    fun `GIVEN a phrase of a chapter not on screen WHEN mapping THEN there is no phrase`() {
        // Given
        val selection = phraseSelection(firstChapter.chapter.copy(chapterNumber = 9))

        // When
        val state = map(selection)

        // Then
        assertNull(state.phraseSelection)
        assertTrue(state.getVerses().all { verse -> verse.selectedPhrase == null })
    }

    @Test
    fun `GIVEN a phrase of another version WHEN mapping THEN there is no phrase`() {
        // Given
        val selection = phraseSelection(firstChapter.chapter.copy(bibleVersionId = "KJV"))

        // When
        val state = map(selection)

        // Then
        assertNull(state.phraseSelection)
        assertTrue(state.getVerses().all { verse -> verse.selectedPhrase == null })
    }

    @Test
    fun `GIVEN a loaded chapter WHEN the hint can be shown THEN shows it`() {
        // Given
        val state = sampleState

        // When
        val result = mapper.mapPhrasePrompts(
            state = state,
            prompts = hintPrompts,
        )

        // Then
        assertTrue(result.isPhraseHintShown)
        assertNull(result.phraseHighlightNotice)
    }

    @Test
    fun `GIVEN a chapter still loading WHEN the hint can be shown THEN holds it back`() {
        // Given
        val state = sampleState.copy(content = ReadContentUiState.Loading)

        // When
        val result = mapper.mapPhrasePrompts(
            state = state,
            prompts = hintPrompts,
        )

        // Then
        assertFalse(result.isPhraseHintShown)
    }

    @Test
    fun `GIVEN the banner of the finished day WHEN the hint can be shown THEN holds it back`() {
        // Given
        val state = sampleState.copy(
            dayCompletionBanner = PlanDayLocationModel(
                weekNumber = 1,
                dayNumber = 2,
                readingPlanType = ReadingPlanType.CHRONOLOGICAL,
            ),
        )

        // When
        val result = mapper.mapPhrasePrompts(
            state = state,
            prompts = hintPrompts,
        )

        // Then
        assertFalse(result.isPhraseHintShown)
    }

    @Test
    fun `GIVEN a stylus notice WHEN mapping the prompts THEN carries it without the hint`() {
        // Given
        val notice = PhraseHighlightNoticeUiModel(strokeNumber = 2)

        // When
        val result = mapper.mapPhrasePrompts(
            state = sampleState,
            prompts = PhrasePromptsUiModel(
                highlightNotice = notice,
                isHintShowable = false,
            ),
        )

        // Then
        assertEquals(
            expected = notice,
            actual = result.phraseHighlightNotice,
        )
        assertFalse(result.isPhraseHintShown)
    }

    private fun map(selection: VerseSelection): ReadUiState = mapper.map(
        data = ReadDataUiModel(
            header = sampleState.header,
            content = ReadContentUiState.Success(chapters = listOf(firstChapter, secondChapter)),
        ),
        settings = sampleState.settings,
        selection = selection,
        overrides = emptyMap(),
        isLoadingPreviousChapter = false,
        isLoadingNextChapter = false,
    )

    // Why: "2" of "Verse 2" up to "Verse" of "Verse 3".
    private fun phraseSelection(chapter: ChapterRef): VerseSelection = VerseSelection(
        chapter = chapter,
        verseNumbers = listOf(2, 3),
        phrase = listOf(
            PhraseFragment(
                ref = VerseRef(
                    chapter = chapter,
                    verseNumber = 2,
                ),
                startOffset = 6,
                endOffset = 7,
                quote = "2",
            ),
            PhraseFragment(
                ref = VerseRef(
                    chapter = chapter,
                    verseNumber = 3,
                ),
                startOffset = 0,
                endOffset = 5,
                quote = "Verse",
            ),
        ),
    )

    private fun ReadUiState.getVerses(): List<VerseUiModel> =
        (content as ReadContentUiState.Success).chapters.flatMap { chapter -> chapter.verses }
}
