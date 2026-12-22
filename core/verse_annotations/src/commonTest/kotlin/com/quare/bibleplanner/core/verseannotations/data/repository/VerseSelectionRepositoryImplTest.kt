package com.quare.bibleplanner.core.verseannotations.data.repository

import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.model.book.ChapterRef
import com.quare.bibleplanner.core.verseannotations.domain.model.VerseSelection
import com.quare.bibleplanner.core.verseannotations.fake.PhraseFixture
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

internal class VerseSelectionRepositoryImplTest {
    private val testChapter = ChapterRef(
        bibleVersionId = "ACF",
        bookId = BookId.GEN,
        chapterNumber = 3,
    )

    private val twoVersePhrase = listOf(
        PhraseFixture.fragment("os céus e a terra."),
        PhraseFixture.fragment(
            quote = "A terra era sem forma",
            verseNumber = 2,
            text = "A terra era sem forma e vazia.",
        ),
    )

    private lateinit var repository: VerseSelectionRepositoryImpl

    @BeforeTest
    fun setUp() {
        repository = VerseSelectionRepositoryImpl()
    }

    @Test
    fun `GIVEN a new repository WHEN reading the selection THEN nothing is selected`() {
        // When
        val selection = repository.selection.value

        // Then
        assertNull(selection)
    }

    @Test
    fun `GIVEN a later verse selected WHEN tapping an earlier verse THEN keeps the selection sorted`() {
        // Given
        toggle(3)

        // When
        toggle(1)

        // Then
        assertEquals(
            expected = listOf(1, 3),
            actual = repository.selection.value?.verseNumbers,
        )
    }

    @Test
    fun `GIVEN two selected verses WHEN tapping one again THEN drops it`() {
        // Given
        toggle(1)
        toggle(2)

        // When
        toggle(1)

        // Then
        assertEquals(
            expected = listOf(2),
            actual = repository.selection.value?.verseNumbers,
        )
    }

    @Test
    fun `GIVEN a single selected verse WHEN deselecting it THEN clears the selection`() {
        // Given
        toggle(1)

        // When
        val selection = toggle(1)

        // Then
        assertNull(selection)
        assertNull(repository.selection.value)
    }

    @Test
    fun `GIVEN selected verses WHEN tapping a verse of another chapter THEN starts over`() {
        // Given
        toggle(1)
        toggle(2)

        // When
        repository.toggle(
            chapter = testChapter.copy(chapterNumber = 4),
            verseNumber = 7,
        )

        // Then
        assertEquals(
            expected = 4,
            actual = repository.selection.value
                ?.chapter
                ?.chapterNumber,
        )
        assertEquals(
            expected = listOf(7),
            actual = repository.selection.value?.verseNumbers,
        )
    }

    @Test
    fun `GIVEN selected verses WHEN tapping the same verse in another version THEN starts over`() {
        // Given
        toggle(1)
        toggle(2)

        // When
        repository.toggle(
            chapter = testChapter.copy(bibleVersionId = "WEB"),
            verseNumber = 2,
        )

        // Then
        assertEquals(
            expected = "WEB",
            actual = repository.selection.value
                ?.chapter
                ?.bibleVersionId,
        )
        assertEquals(
            expected = listOf(2),
            actual = repository.selection.value?.verseNumbers,
        )
    }

    @Test
    fun `GIVEN a selected verse WHEN clearing THEN empties the selection`() {
        // Given
        toggle(1)

        // When
        repository.clear()

        // Then
        assertNull(repository.selection.value)
    }

    @Test
    fun `GIVEN nothing selected WHEN selecting a phrase THEN lists the verses it runs through`() {
        // Given
        val phrase = twoVersePhrase

        // When
        repository.selectPhrase(phrase)

        // Then
        assertEquals(
            expected = VerseSelection(
                chapter = PhraseFixture.chapter,
                verseNumbers = listOf(1, 2),
                phrase = phrase,
            ),
            actual = repository.selection.value,
        )
    }

    @Test
    fun `GIVEN whole verses of another chapter selected WHEN selecting a phrase THEN the phrase replaces them`() {
        // Given
        toggle(5)

        // When
        repository.selectPhrase(twoVersePhrase)

        // Then
        assertEquals(
            expected = VerseSelection(
                chapter = PhraseFixture.chapter,
                verseNumbers = listOf(1, 2),
                phrase = twoVersePhrase,
            ),
            actual = repository.selection.value,
        )
    }

    @Test
    fun `GIVEN whole verses of the same chapter selected WHEN selecting a phrase THEN drops the verses outside it`() {
        // Given
        repository.toggle(
            chapter = PhraseFixture.chapter,
            verseNumber = 9,
        )

        // When
        repository.selectPhrase(twoVersePhrase)

        // Then
        assertEquals(
            expected = listOf(1, 2),
            actual = repository.selection.value?.verseNumbers,
        )
    }

    @Test
    fun `GIVEN a selected phrase WHEN selecting another phrase THEN only the new one stays`() {
        // Given
        repository.selectPhrase(twoVersePhrase)
        val newPhrase = listOf(PhraseFixture.fragment("Deus criou"))

        // When
        repository.selectPhrase(newPhrase)

        // Then
        assertEquals(
            expected = VerseSelection(
                chapter = PhraseFixture.chapter,
                verseNumbers = listOf(1),
                phrase = newPhrase,
            ),
            actual = repository.selection.value,
        )
    }

    @Test
    fun `GIVEN a selected phrase WHEN selecting whole verses THEN selects the verses it runs through`() {
        // Given
        repository.selectPhrase(twoVersePhrase)

        // When
        repository.selectWholeVerses()

        // Then
        assertEquals(
            expected = VerseSelection(
                chapter = PhraseFixture.chapter,
                verseNumbers = listOf(1, 2),
                phrase = emptyList(),
            ),
            actual = repository.selection.value,
        )
    }

    @Test
    fun `GIVEN whole verses selected WHEN selecting whole verses THEN changes nothing`() {
        // Given
        val selection = toggle(1)

        // When
        repository.selectWholeVerses()

        // Then
        assertEquals(
            expected = selection,
            actual = repository.selection.value,
        )
    }

    @Test
    fun `GIVEN nothing selected WHEN selecting whole verses THEN still nothing is selected`() {
        // When
        repository.selectWholeVerses()

        // Then
        assertNull(repository.selection.value)
    }

    @Test
    fun `GIVEN a selected phrase WHEN tapping one of its verses THEN selects that whole verse alone`() {
        // Given
        repository.selectPhrase(twoVersePhrase)

        // When
        val selection = repository.toggle(
            chapter = PhraseFixture.chapter,
            verseNumber = 2,
        )

        // Then
        assertEquals(
            expected = VerseSelection(
                chapter = PhraseFixture.chapter,
                verseNumbers = listOf(2),
                phrase = emptyList(),
            ),
            actual = selection,
        )
        assertEquals(
            expected = selection,
            actual = repository.selection.value,
        )
    }

    @Test
    fun `GIVEN a selected phrase WHEN tapping a verse outside it THEN selects that whole verse alone`() {
        // Given
        repository.selectPhrase(twoVersePhrase)

        // When
        repository.toggle(
            chapter = PhraseFixture.chapter,
            verseNumber = 7,
        )

        // Then
        assertEquals(
            expected = VerseSelection(
                chapter = PhraseFixture.chapter,
                verseNumbers = listOf(7),
                phrase = emptyList(),
            ),
            actual = repository.selection.value,
        )
    }

    @Test
    fun `GIVEN a phrase turned into whole verses WHEN tapping another verse THEN adds it to them`() {
        // Given
        repository.selectPhrase(twoVersePhrase)
        repository.selectWholeVerses()

        // When
        repository.toggle(
            chapter = PhraseFixture.chapter,
            verseNumber = 3,
        )

        // Then
        assertEquals(
            expected = listOf(1, 2, 3),
            actual = repository.selection.value?.verseNumbers,
        )
    }

    @Test
    fun `GIVEN a selected phrase WHEN clearing THEN empties the selection`() {
        // Given
        repository.selectPhrase(twoVersePhrase)

        // When
        repository.clear()

        // Then
        assertNull(repository.selection.value)
    }

    private fun toggle(verseNumber: Int): VerseSelection? = repository.toggle(
        chapter = testChapter,
        verseNumber = verseNumber,
    )
}
