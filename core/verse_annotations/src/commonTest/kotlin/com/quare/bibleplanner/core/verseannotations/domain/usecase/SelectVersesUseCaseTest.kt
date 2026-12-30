package com.quare.bibleplanner.core.verseannotations.domain.usecase

import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.model.book.ChapterRef
import com.quare.bibleplanner.core.verseannotations.data.repository.VerseSelectionRepositoryImpl
import com.quare.bibleplanner.core.verseannotations.domain.model.VerseSelection
import com.quare.bibleplanner.core.verseannotations.domain.usecase.impl.SelectVersesUseCase
import com.quare.bibleplanner.core.verseannotations.fake.PhraseFixture
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals

internal class SelectVersesUseCaseTest {
    private val testChapter = ChapterRef(
        bibleVersionId = "ACF",
        bookId = BookId.GEN,
        chapterNumber = 3,
    )
    private lateinit var repository: VerseSelectionRepositoryImpl
    private lateinit var selectVerses: SelectVersesUseCase

    @BeforeTest
    fun setUp() {
        repository = VerseSelectionRepositoryImpl()
        selectVerses = SelectVersesUseCase(repository)
    }

    @Test
    fun `GIVEN a selected verse WHEN selecting others THEN only those are selected in order`() {
        // Given
        repository.toggle(
            chapter = testChapter,
            verseNumber = 2,
        )

        // When
        selectVerses(
            chapter = testChapter,
            verseNumbers = listOf(5, 4),
        )

        // Then
        assertEquals(
            expected = VerseSelection(
                chapter = testChapter,
                verseNumbers = listOf(4, 5),
                phrase = emptyList(),
            ),
            actual = repository.selection.value,
        )
    }

    @Test
    fun `GIVEN a selected phrase WHEN selecting a verse THEN the phrase is gone`() {
        // Given
        repository.selectPhrase(listOf(PhraseFixture.fragment("os céus e a terra.")))

        // When
        selectVerses(
            chapter = testChapter,
            verseNumbers = listOf(1),
        )

        // Then
        assertEquals(
            expected = VerseSelection(
                chapter = testChapter,
                verseNumbers = listOf(1),
                phrase = emptyList(),
            ),
            actual = repository.selection.value,
        )
    }
}
