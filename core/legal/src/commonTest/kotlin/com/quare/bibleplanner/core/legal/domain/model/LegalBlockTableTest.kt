package com.quare.bibleplanner.core.legal.domain.model

import kotlin.test.Test
import kotlin.test.assertEquals

internal class LegalBlockTableTest {
    @Test
    fun `GIVEN a row with every cell WHEN listing its details THEN names each cell after the first by its column`() {
        // Given
        val row = row("Sync", "Reading progress", "Contract")
        val table = table(
            header = listOf("Purpose", "Data", "Legal basis"),
            row = row,
        )

        // When
        val details = table.detailsOf(row)

        // Then
        assertEquals(
            listOf("Data" to "Reading progress", "Legal basis" to "Contract"),
            details.map { it.label?.plain to it.text.plain },
        )
    }

    @Test
    fun `GIVEN a row with an empty cell WHEN listing its details THEN leaves it out and the next keeps its column`() {
        // Given
        val row = row("Sync", "", "Contract")
        val table = table(
            header = listOf("Purpose", "Data", "Legal basis"),
            row = row,
        )

        // When
        val details = table.detailsOf(row)

        // Then
        assertEquals(
            listOf("Legal basis" to "Contract"),
            details.map { it.label?.plain to it.text.plain },
        )
    }

    @Test
    fun `GIVEN a row with only its first cell WHEN listing its details THEN there are none`() {
        // Given
        val row = row("Sync")
        val table = table(
            header = listOf("Purpose"),
            row = row,
        )

        // When
        val details = table.detailsOf(row)

        // Then
        assertEquals(emptyList(), details)
    }

    @Test
    fun `GIVEN a header shorter than the row WHEN listing its details THEN the extra cell has no label`() {
        // Given
        val row = row("Sync", "Reading progress", "Contract")
        val table = table(
            header = listOf("Purpose", "Data"),
            row = row,
        )

        // When
        val details = table.detailsOf(row)

        // Then
        assertEquals(
            listOf("Data" to "Reading progress", null to "Contract"),
            details.map { it.label?.plain to it.text.plain },
        )
    }

    private fun table(
        header: List<String>,
        row: LegalTableRow,
    ): LegalBlock.Table = LegalBlock.Table(
        header = header.map(::text),
        rows = listOf(row),
    )

    private fun row(vararg cells: String): LegalTableRow = LegalTableRow(cells.map(::text))

    private fun text(value: String): LegalText = LegalText(
        listOf(
            LegalSpan(
                text = value,
                isBold = false,
                link = null,
            ),
        ),
    )
}
