package com.quare.bibleplanner.core.search.presentation

import com.quare.bibleplanner.core.search.domain.model.NameMatchCorrection
import com.quare.bibleplanner.core.search.presentation.model.SearchCorrectionModel
import com.quare.bibleplanner.core.search.presentation.model.SearchSuggestionModel
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

internal class SearchCorrectionFactoryTest {
    private val names = mapOf(
        "nvi" to "Nova Versão Internacional",
        "ara" to "Almeida Revista e Atualizada",
        "arc" to "Almeida Revista e Corrigida",
        "acf" to "Almeida Corrigida Fiel",
        "naa" to "Nova Almeida Atualizada",
        "kjv" to "King James Version",
    )

    @Test
    fun `GIVEN no correction WHEN building the correction THEN returns null`() {
        // Given
        val correction: NameMatchCorrection<String>? = null

        // When
        val model = buildSearchCorrection(
            correction = correction,
            typedQuery = "nova",
            names = names,
            shownIds = listOf("nvi"),
            isAllowed = { true },
        )

        // Then
        assertNull(model)
    }

    @Test
    fun `GIVEN a correction but nothing shown WHEN building the correction THEN returns null`() {
        // Given
        val correction = NameMatchCorrection(
            id = "nvi",
            alternatives = listOf("naa"),
        )

        // When
        val model = buildSearchCorrection(
            correction = correction,
            typedQuery = "nobva",
            names = names,
            shownIds = emptyList(),
            isAllowed = { true },
        )

        // Then
        assertNull(model)
    }

    @Test
    fun `GIVEN the corrected item shown WHEN building the correction THEN names the corrected item`() {
        // Given
        val correction = NameMatchCorrection(
            id = "ara",
            alternatives = emptyList(),
        )

        // When
        val model = buildSearchCorrection(
            correction = correction,
            typedQuery = "almieda",
            names = names,
            shownIds = listOf(
                "acf",
                "ara",
            ),
            isAllowed = { true },
        )

        // Then
        assertEquals(
            SearchCorrectionModel(
                shownName = "Almeida Revista e Atualizada",
                typedQuery = "almieda",
                suggestions = emptyList(),
            ),
            model,
        )
    }

    @Test
    fun `GIVEN the corrected item hidden WHEN building the correction THEN names the first shown item`() {
        // Given
        val correction = NameMatchCorrection(
            id = "ara",
            alternatives = emptyList(),
        )

        // When
        val model = buildSearchCorrection(
            correction = correction,
            typedQuery = "almieda",
            names = names,
            shownIds = listOf(
                "arc",
                "acf",
            ),
            isAllowed = { true },
        )

        // Then
        assertEquals("Almeida Revista e Corrigida", model?.shownName)
    }

    @Test
    fun `GIVEN a typed query with surrounding spaces WHEN building the correction THEN trims it`() {
        // Given
        val typedQuery = "  almieda  "

        // When
        val model = buildSearchCorrection(
            correction = NameMatchCorrection(
                id = "ara",
                alternatives = emptyList(),
            ),
            typedQuery = typedQuery,
            names = names,
            shownIds = listOf("ara"),
            isAllowed = { true },
        )

        // Then
        assertEquals("almieda", model?.typedQuery)
    }

    @Test
    fun `GIVEN alternatives WHEN building the correction THEN suggests them in order with their names`() {
        // Given
        val correction = NameMatchCorrection(
            id = "ara",
            alternatives = listOf(
                "arc",
                "naa",
            ),
        )

        // When
        val model = buildSearchCorrection(
            correction = correction,
            typedQuery = "almieda",
            names = names,
            shownIds = listOf("ara"),
            isAllowed = { true },
        )

        // Then
        assertEquals(
            listOf(
                SearchSuggestionModel(
                    id = "arc",
                    name = "Almeida Revista e Corrigida",
                ),
                SearchSuggestionModel(
                    id = "naa",
                    name = "Nova Almeida Atualizada",
                ),
            ),
            model?.suggestions,
        )
    }

    @Test
    fun `GIVEN alternatives the filters hide WHEN building the correction THEN leaves them out of the suggestions`() {
        // Given
        val downloadedIds = setOf(
            "ara",
            "naa",
        )

        // When
        val model = buildSearchCorrection(
            correction = NameMatchCorrection(
                id = "ara",
                alternatives = listOf(
                    "arc",
                    "naa",
                ),
            ),
            typedQuery = "almieda",
            names = names,
            shownIds = listOf("ara"),
            isAllowed = { id -> id in downloadedIds },
        )

        // Then
        assertEquals(
            listOf(
                SearchSuggestionModel(
                    id = "naa",
                    name = "Nova Almeida Atualizada",
                ),
            ),
            model?.suggestions,
        )
    }

    @Test
    fun `GIVEN alternatives without a name WHEN building the correction THEN leaves them out of the suggestions`() {
        // Given
        val correction = NameMatchCorrection(
            id = "ara",
            alternatives = listOf(
                "unknown",
                "arc",
            ),
        )

        // When
        val model = buildSearchCorrection(
            correction = correction,
            typedQuery = "almieda",
            names = names,
            shownIds = listOf("ara"),
            isAllowed = { true },
        )

        // Then
        assertEquals(
            listOf(
                SearchSuggestionModel(
                    id = "arc",
                    name = "Almeida Revista e Corrigida",
                ),
            ),
            model?.suggestions,
        )
    }

    @Test
    fun `GIVEN more than three alternatives WHEN building the correction THEN suggests only the first three`() {
        // Given
        val correction = NameMatchCorrection(
            id = "ara",
            alternatives = listOf(
                "arc",
                "acf",
                "naa",
                "nvi",
                "kjv",
            ),
        )

        // When
        val model = buildSearchCorrection(
            correction = correction,
            typedQuery = "almieda",
            names = names,
            shownIds = listOf("ara"),
            isAllowed = { true },
        )

        // Then
        assertEquals(
            listOf(
                "arc",
                "acf",
                "naa",
            ),
            model?.suggestions?.map(SearchSuggestionModel<String>::id),
        )
    }

    @Test
    fun `GIVEN hidden alternatives among many WHEN building the correction THEN fills three with allowed ones`() {
        // Given
        val hiddenId = "acf"

        // When
        val model = buildSearchCorrection(
            correction = NameMatchCorrection(
                id = "ara",
                alternatives = listOf(
                    "arc",
                    "acf",
                    "naa",
                    "nvi",
                    "kjv",
                ),
            ),
            typedQuery = "almieda",
            names = names,
            shownIds = listOf("ara"),
            isAllowed = { id -> id != hiddenId },
        )

        // Then
        assertEquals(
            listOf(
                "arc",
                "naa",
                "nvi",
            ),
            model?.suggestions?.map(SearchSuggestionModel<String>::id),
        )
    }

    @Test
    fun `GIVEN a shown item without a name WHEN building the correction THEN names it by its id`() {
        // Given
        val shownIds = listOf("unknown")

        // When
        val model = buildSearchCorrection(
            correction = NameMatchCorrection(
                id = "ara",
                alternatives = emptyList(),
            ),
            typedQuery = "almieda",
            names = names,
            shownIds = shownIds,
            isAllowed = { true },
        )

        // Then
        assertEquals("unknown", model?.shownName)
    }
}
