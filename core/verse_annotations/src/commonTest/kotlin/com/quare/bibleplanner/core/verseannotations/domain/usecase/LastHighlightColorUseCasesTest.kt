package com.quare.bibleplanner.core.verseannotations.domain.usecase

import com.quare.bibleplanner.core.verseannotations.domain.model.HighlightColor
import com.quare.bibleplanner.core.verseannotations.domain.repository.LastHighlightColorRepository
import com.quare.bibleplanner.core.verseannotations.domain.usecase.impl.LoadLastHighlightColorUseCase
import com.quare.bibleplanner.core.verseannotations.domain.usecase.impl.SaveLastHighlightColorUseCase
import com.quare.bibleplanner.core.verseannotations.fake.FakeHighlightPaletteRepository
import com.quare.bibleplanner.core.verseannotations.fake.PhraseFixture
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

internal class LastHighlightColorUseCasesTest {
    private val customColor = HighlightColor.Custom(
        hue = 265,
        saturation = 45,
        lightness = 62,
    )
    private lateinit var loadLastHighlightColor: LoadLastHighlightColorUseCase
    private lateinit var saveLastHighlightColor: SaveLastHighlightColorUseCase

    @Test
    fun `GIVEN a free user who never used a color WHEN loading THEN paints with yellow`() = runTest {
        // Given
        prepareScenario(
            lastColor = null,
            isProUser = false,
        )

        // When
        val color = loadLastHighlightColor()

        // Then
        assertEquals(
            expected = PhraseFixture.yellow,
            actual = color,
        )
    }

    @Test
    fun `GIVEN a Pro user who never used a color WHEN loading THEN paints with yellow`() = runTest {
        // Given
        prepareScenario(
            lastColor = null,
            isProUser = true,
        )

        // When
        val color = loadLastHighlightColor()

        // Then
        assertEquals(
            expected = PhraseFixture.yellow,
            actual = color,
        )
    }

    @Test
    fun `GIVEN a free user whose last color is free WHEN loading THEN paints with it`() = runTest {
        // Given
        prepareScenario(
            lastColor = PhraseFixture.green,
            isProUser = false,
        )

        // When
        val color = loadLastHighlightColor()

        // Then
        assertEquals(
            expected = PhraseFixture.green,
            actual = color,
        )
    }

    @Test
    fun `GIVEN a Pro preset picked before Pro ended WHEN loading THEN paints with yellow`() = runTest {
        // Given
        prepareScenario(
            lastColor = PhraseFixture.pink,
            isProUser = false,
        )

        // When
        val color = loadLastHighlightColor()

        // Then
        assertEquals(
            expected = PhraseFixture.yellow,
            actual = color,
        )
    }

    @Test
    fun `GIVEN a custom mix picked before Pro ended WHEN loading THEN paints with yellow`() = runTest {
        // Given
        prepareScenario(
            lastColor = customColor,
            isProUser = false,
        )

        // When
        val color = loadLastHighlightColor()

        // Then
        assertEquals(
            expected = PhraseFixture.yellow,
            actual = color,
        )
    }

    @Test
    fun `GIVEN a Pro user whose last color is a Pro preset WHEN loading THEN paints with it`() = runTest {
        // Given
        prepareScenario(
            lastColor = PhraseFixture.pink,
            isProUser = true,
        )

        // When
        val color = loadLastHighlightColor()

        // Then
        assertEquals(
            expected = PhraseFixture.pink,
            actual = color,
        )
    }

    @Test
    fun `GIVEN a Pro user whose last color is a custom mix WHEN loading THEN paints with it`() = runTest {
        // Given
        prepareScenario(
            lastColor = customColor,
            isProUser = true,
        )

        // When
        val color = loadLastHighlightColor()

        // Then
        assertEquals(
            expected = customColor,
            actual = color,
        )
    }

    @Test
    fun `GIVEN a Pro color and a store that never answers WHEN loading THEN paints with yellow`() = runTest {
        // Given
        prepareScenario(
            lastColor = PhraseFixture.pink,
            isProUser = null,
        )

        // When
        val color = loadLastHighlightColor()

        // Then
        assertEquals(
            expected = PhraseFixture.yellow,
            actual = color,
        )
    }

    @Test
    fun `GIVEN a custom mix deleted from the palette WHEN loading THEN paints with yellow`() = runTest {
        // Given
        prepareScenario(
            lastColor = customColor,
            isProUser = true,
            paletteColors = emptyList(),
        )

        // When
        val color = loadLastHighlightColor()

        // Then
        assertEquals(
            expected = PhraseFixture.yellow,
            actual = color,
        )
    }

    @Test
    fun `GIVEN a color used before WHEN saving another THEN paints with the new one`() = runTest {
        // Given
        prepareScenario(
            lastColor = PhraseFixture.yellow,
            isProUser = false,
        )

        // When
        saveLastHighlightColor(PhraseFixture.green)

        // Then
        assertEquals(
            expected = PhraseFixture.green,
            actual = loadLastHighlightColor(),
        )
    }

    private fun prepareScenario(
        lastColor: HighlightColor?,
        isProUser: Boolean?,
        paletteColors: List<HighlightColor.Custom> = listOf(customColor),
    ) {
        val repository = FakeLastHighlightColorRepository(lastColor)
        loadLastHighlightColor = LoadLastHighlightColorUseCase(
            lastHighlightColorRepository = repository,
            highlightPaletteRepository = FakeHighlightPaletteRepository(paletteColors),
            observeIsProUser = { isProUser?.let(::flowOf) ?: MutableSharedFlow() },
        )
        saveLastHighlightColor = SaveLastHighlightColorUseCase(repository)
    }
}

private class FakeLastHighlightColorRepository(
    private var color: HighlightColor?,
) : LastHighlightColorRepository {
    override suspend fun loadColor(): HighlightColor? = color

    override suspend fun saveColor(color: HighlightColor) {
        this.color = color
    }
}
