package com.quare.bibleplanner.core.search.domain.usecase.impl

import com.quare.bibleplanner.core.search.domain.model.NameMatchCorrection
import com.quare.bibleplanner.core.search.domain.model.NameMatchResult
import kotlin.test.Test
import kotlin.test.assertEquals

// Why: the matching keyed by String ids, as series and Bible versions use it; books have their own suite in core/books.
internal class MatchNamesUseCaseTest {
    private val matchNames = MatchNamesUseCase()
    private val names = mapOf(
        "gen" to "Gênesis",
        "exo" to "Êxodo",
        "jhn" to "João",
        "1jn" to "1 João",
        "job" to "Jó",
        "jos" to "Josué",
    )

    @Test
    fun `GIVEN a name typed in another case without its accents WHEN matching THEN finds it without a correction`() {
        // Given
        val query = "EXODO"

        // When
        val result = matchNames(
            query = query,
            names = names,
        )

        // Then
        assertEquals(
            NameMatchResult(
                ids = listOf("exo"),
                correction = null,
                searchedText = "exodo",
            ),
            result,
        )
    }

    @Test
    fun `GIVEN part of several names WHEN matching THEN finds every name containing it in the names order`() {
        // Given
        val query = "jo"

        // When
        val result = matchNames(
            query = query,
            names = names,
        )

        // Then
        assertEquals(
            NameMatchResult(
                ids = listOf(
                    "jhn",
                    "1jn",
                    "job",
                    "jos",
                ),
                correction = null,
                searchedText = "jo",
            ),
            result,
        )
    }

    @Test
    fun `GIVEN an abbreviation WHEN matching THEN finds the name containing it`() {
        // Given
        val versions = mapOf(
            "nvi" to "NVI Nova Versão Internacional",
            "ara" to "ARA Almeida Revista e Atualizada",
        )

        // When
        val result = matchNames(
            query = "ara",
            names = versions,
        )

        // Then
        assertEquals(
            NameMatchResult(
                ids = listOf("ara"),
                correction = null,
                searchedText = "ara",
            ),
            result,
        )
    }

    @Test
    fun `GIVEN a misspelled name WHEN matching THEN finds the closest name with a correction`() {
        // Given
        val query = "genezis"

        // When
        val result = matchNames(
            query = query,
            names = names,
        )

        // Then
        assertEquals(
            NameMatchResult(
                ids = listOf("gen"),
                correction = NameMatchCorrection(
                    id = "gen",
                    alternatives = emptyList(),
                ),
                searchedText = "genezis",
            ),
            result,
        )
    }

    @Test
    fun `GIVEN a misspelled name with numbered names WHEN matching THEN brings the numbered names too`() {
        // Given
        val query = "joaa"

        // When
        val result = matchNames(
            query = query,
            names = names,
        )

        // Then
        assertEquals(
            NameMatchResult(
                ids = listOf(
                    "jhn",
                    "1jn",
                ),
                correction = NameMatchCorrection(
                    id = "jhn",
                    alternatives = emptyList(),
                ),
                searchedText = "joaa",
            ),
            result,
        )
    }

    @Test
    fun `GIVEN two names equally close to a typo WHEN matching THEN corrects to the first and offers the other`() {
        // Given
        val versions = mapOf(
            "mara" to "Mara",
            "sara" to "Sara",
        )

        // When
        val result = matchNames(
            query = "lara",
            names = versions,
        )

        // Then
        assertEquals(
            NameMatchResult(
                ids = listOf("mara"),
                correction = NameMatchCorrection(
                    id = "mara",
                    alternatives = listOf("sara"),
                ),
                searchedText = "lara",
            ),
            result,
        )
    }

    @Test
    fun `GIVEN two names equally close to a typo in the other order WHEN matching THEN corrects to the new first`() {
        // Given
        val versions = mapOf(
            "sara" to "Sara",
            "mara" to "Mara",
        )

        // When
        val result = matchNames(
            query = "lara",
            names = versions,
        )

        // Then
        assertEquals(
            NameMatchResult(
                ids = listOf("sara"),
                correction = NameMatchCorrection(
                    id = "sara",
                    alternatives = listOf("mara"),
                ),
                searchedText = "lara",
            ),
            result,
        )
    }

    @Test
    fun `GIVEN text close to no name WHEN matching THEN finds nothing without a correction`() {
        // Given
        val query = "xyzwvq"

        // When
        val result = matchNames(
            query = query,
            names = names,
        )

        // Then
        assertEquals(
            NameMatchResult(
                ids = emptyList<String>(),
                correction = null,
                searchedText = "xyzwvq",
            ),
            result,
        )
    }

    @Test
    fun `GIVEN two letters matching no name WHEN matching THEN finds nothing without a correction`() {
        // Given
        val query = "xq"

        // When
        val result = matchNames(
            query = query,
            names = names,
        )

        // Then
        assertEquals(
            NameMatchResult(
                ids = emptyList<String>(),
                correction = null,
                searchedText = "xq",
            ),
            result,
        )
    }

    @Test
    fun `GIVEN a blank query WHEN matching THEN finds every name without a correction`() {
        // Given
        val query = "   "

        // When
        val result = matchNames(
            query = query,
            names = names,
        )

        // Then
        assertEquals(
            NameMatchResult(
                ids = names.keys.toList(),
                correction = null,
                searchedText = "",
            ),
            result,
        )
    }

    @Test
    fun `GIVEN a query of only punctuation WHEN matching THEN finds nothing without a correction`() {
        // Given
        val query = "?!."

        // When
        val result = matchNames(
            query = query,
            names = names,
        )

        // Then
        assertEquals(
            NameMatchResult(
                ids = emptyList<String>(),
                correction = null,
                searchedText = "",
            ),
            result,
        )
    }

    @Test
    fun `GIVEN no names WHEN matching a name THEN finds nothing without a correction`() {
        // Given
        val noNames = emptyMap<String, String>()

        // When
        val result = matchNames(
            query = "genesis",
            names = noNames,
        )

        // Then
        assertEquals(
            NameMatchResult(
                ids = emptyList<String>(),
                correction = null,
                searchedText = "genesis",
            ),
            result,
        )
    }

    @Test
    fun `GIVEN no names WHEN matching a blank query THEN finds nothing without a correction`() {
        // Given
        val noNames = emptyMap<String, String>()

        // When
        val result = matchNames(
            query = "",
            names = noNames,
        )

        // Then
        assertEquals(
            NameMatchResult(
                ids = emptyList<String>(),
                correction = null,
                searchedText = "",
            ),
            result,
        )
    }
}
