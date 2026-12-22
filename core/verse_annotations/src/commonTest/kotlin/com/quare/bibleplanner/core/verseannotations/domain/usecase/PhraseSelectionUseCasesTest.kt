package com.quare.bibleplanner.core.verseannotations.domain.usecase

import com.quare.bibleplanner.core.verseannotations.data.repository.VerseSelectionRepositoryImpl
import com.quare.bibleplanner.core.verseannotations.domain.model.VerseSelection
import com.quare.bibleplanner.core.verseannotations.domain.usecase.impl.SelectPhraseUseCase
import com.quare.bibleplanner.core.verseannotations.domain.usecase.impl.SelectWholeVersesUseCase
import com.quare.bibleplanner.core.verseannotations.fake.PhraseFixture
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

internal class PhraseSelectionUseCasesTest {
    private val phrase = listOf(PhraseFixture.fragment("Deus criou"))
    private lateinit var repository: VerseSelectionRepositoryImpl
    private lateinit var selectPhrase: SelectPhraseUseCase
    private lateinit var selectWholeVerses: SelectWholeVersesUseCase

    @BeforeTest
    fun setUp() {
        repository = VerseSelectionRepositoryImpl()
        selectPhrase = SelectPhraseUseCase(repository)
        selectWholeVerses = SelectWholeVersesUseCase(repository)
    }

    @Test
    fun `GIVEN nothing selected WHEN selecting a phrase THEN the shared selection holds it`() {
        // When
        selectPhrase(phrase)

        // Then
        assertEquals(
            expected = VerseSelection(
                chapter = PhraseFixture.chapter,
                verseNumbers = listOf(1),
                phrase = phrase,
            ),
            actual = repository.selection.value,
        )
    }

    @Test
    fun `GIVEN nothing selected WHEN selecting a phrase with no fragment THEN selects nothing`() {
        // When
        selectPhrase(emptyList())

        // Then
        assertNull(repository.selection.value)
    }

    @Test
    fun `GIVEN whole verses selected WHEN selecting a phrase with no fragment THEN they stay selected`() {
        // Given
        val selection = repository.toggle(
            chapter = PhraseFixture.chapter,
            verseNumber = 4,
        )

        // When
        selectPhrase(emptyList())

        // Then
        assertEquals(
            expected = selection,
            actual = repository.selection.value,
        )
    }

    @Test
    fun `GIVEN a selected phrase WHEN selecting a phrase with no fragment THEN the phrase stays selected`() {
        // Given
        selectPhrase(phrase)

        // When
        selectPhrase(emptyList())

        // Then
        assertEquals(
            expected = phrase,
            actual = repository.selection.value?.phrase,
        )
    }

    @Test
    fun `GIVEN a selected phrase WHEN selecting whole verses THEN the shared selection holds its verses`() {
        // Given
        selectPhrase(phrase)

        // When
        selectWholeVerses()

        // Then
        assertEquals(
            expected = VerseSelection(
                chapter = PhraseFixture.chapter,
                verseNumbers = listOf(1),
                phrase = emptyList(),
            ),
            actual = repository.selection.value,
        )
    }
}
