package com.quare.bibleplanner.core.search.presentation

import com.quare.bibleplanner.core.search.domain.model.NameMatchCorrection
import com.quare.bibleplanner.core.search.domain.usecase.impl.MatchNamesUseCase
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals

internal class NameSearchTest {
    private val names = mapOf(
        "jhn" to "João",
        "1jn" to "1 João",
        "2jn" to "2 João",
        "jp" to "João Paulo",
        "job" to "Jó",
        "jos" to "Josué",
    )
    private val namesContainingJo = setOf(
        "jhn",
        "1jn",
        "2jn",
        "jp",
        "job",
        "jos",
    )
    private val namesContainingJoao = setOf(
        "jhn",
        "1jn",
        "2jn",
        "jp",
    )
    private lateinit var nameSearch: NameSearch<String>

    @BeforeTest
    fun setUp() {
        nameSearch = NameSearch(matchNames = MatchNamesUseCase())
    }

    @Test
    fun `GIVEN a name typed in another case without its accent WHEN searching THEN finds every name containing it`() {
        // Given
        val query = "JOAO"

        // When
        val result = nameSearch.search(
            query = query,
            names = names,
        )

        // Then
        assertEquals(
            NameSearchResult(
                ids = namesContainingJoao,
                correction = null,
                pinnedName = null,
                searchedText = "joao",
            ),
            result,
        )
    }

    @Test
    fun `GIVEN a misspelled name WHEN searching THEN finds the closest name with a correction`() {
        // Given
        val query = "Jsoue"

        // When
        val result = nameSearch.search(
            query = query,
            names = names,
        )

        // Then
        assertEquals(
            NameSearchResult(
                ids = setOf("jos"),
                correction = NameMatchCorrection(
                    id = "jos",
                    alternatives = emptyList(),
                ),
                pinnedName = null,
                searchedText = "jsoue",
            ),
            result,
        )
    }

    @Test
    fun `GIVEN two names equally close to a typo WHEN searching THEN corrects to the first in the names order`() {
        // Given
        val versions = mapOf(
            "mara" to "Mara",
            "sara" to "Sara",
        )

        // When
        val result = nameSearch.search(
            query = "Lara",
            names = versions,
        )

        // Then
        assertEquals(
            NameSearchResult(
                ids = setOf("mara"),
                correction = NameMatchCorrection(
                    id = "mara",
                    alternatives = listOf("sara"),
                ),
                pinnedName = null,
                searchedText = "lara",
            ),
            result,
        )
    }

    @Test
    fun `GIVEN a pinned id whose name is the query WHEN searching THEN shows only that name and its numbered names`() {
        // Given
        nameSearch.pin("jhn")

        // When
        val result = nameSearch.search(
            query = "João",
            names = names,
        )

        // Then
        assertEquals(
            NameSearchResult(
                ids = setOf(
                    "jhn",
                    "1jn",
                    "2jn",
                ),
                correction = null,
                pinnedName = "João",
                searchedText = "joao",
            ),
            result,
        )
    }

    @Test
    fun `GIVEN a pinned short name WHEN searching it THEN shows only that name instead of every name containing it`() {
        // Given
        nameSearch.pin("job")

        // When
        val result = nameSearch.search(
            query = "Jó",
            names = names,
        )

        // Then
        assertEquals(
            NameSearchResult(
                ids = setOf("job"),
                correction = null,
                pinnedName = "Jó",
                searchedText = "jo",
            ),
            result,
        )
    }

    @Test
    fun `GIVEN a pinned item a filter hid WHEN the filter shows it again THEN keeps it pinned`() {
        // Given
        nameSearch.pin("job")
        nameSearch.search(
            query = "Jó",
            names = names - "job",
        )

        // When
        val result = nameSearch.search(
            query = "Jó",
            names = names,
        )

        // Then
        assertEquals(setOf("job"), result.ids)
        assertEquals("Jó", result.pinnedName)
    }

    @Test
    fun `GIVEN a pinned id WHEN searching another text THEN searches as if nothing were pinned`() {
        // Given
        nameSearch.pin("job")

        // When
        val result = nameSearch.search(
            query = "Jo",
            names = names,
        )

        // Then
        assertEquals(
            NameSearchResult(
                ids = namesContainingJo,
                correction = null,
                pinnedName = null,
                searchedText = "jo",
            ),
            result,
        )
    }

    @Test
    fun `GIVEN a pin dropped by a changed query WHEN searching the pinned name again THEN ignores the pin`() {
        // Given
        nameSearch.pin("job")
        nameSearch.search(
            query = "Jo",
            names = names,
        )

        // When
        val result = nameSearch.search(
            query = "Jó",
            names = names,
        )

        // Then
        assertEquals(
            NameSearchResult(
                ids = namesContainingJo,
                correction = null,
                pinnedName = null,
                searchedText = "jo",
            ),
            result,
        )
    }

    @Test
    fun `GIVEN an unpinned id WHEN searching its name THEN searches as if nothing were pinned`() {
        // Given
        nameSearch.pin("job")
        nameSearch.unpin()

        // When
        val result = nameSearch.search(
            query = "Jó",
            names = names,
        )

        // Then
        assertEquals(
            NameSearchResult(
                ids = namesContainingJo,
                correction = null,
                pinnedName = null,
                searchedText = "jo",
            ),
            result,
        )
    }

    @Test
    fun `GIVEN a pinned id missing from the names WHEN searching THEN searches as if nothing were pinned`() {
        // Given
        nameSearch.pin("unknown")

        // When
        val result = nameSearch.search(
            query = "Jó",
            names = names,
        )

        // Then
        assertEquals(
            NameSearchResult(
                ids = namesContainingJo,
                correction = null,
                pinnedName = null,
                searchedText = "jo",
            ),
            result,
        )
    }

    @Test
    fun `GIVEN no names WHEN searching THEN finds nothing without a correction`() {
        // Given
        val noNames = emptyMap<String, String>()

        // When
        val result = nameSearch.search(
            query = "João",
            names = noNames,
        )

        // Then
        assertEquals(
            NameSearchResult(
                ids = emptySet<String>(),
                correction = null,
                pinnedName = null,
                searchedText = "joao",
            ),
            result,
        )
    }
}
