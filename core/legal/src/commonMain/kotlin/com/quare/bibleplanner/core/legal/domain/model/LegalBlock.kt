package com.quare.bibleplanner.core.legal.domain.model

sealed interface LegalBlock {
    /*
     * Why: a section's title, its number included as the text writes it ("9. Security"), since the texts refer to one
     * another by it. anchor is what a link to it names (/privacy#security), the same in every language.
     */
    data class Section(
        val anchor: String,
        val title: LegalText,
    ) : LegalBlock

    // Why: a smaller title inside a section.
    data class Heading(
        val text: LegalText,
    ) : LegalBlock

    data class Paragraph(
        val text: LegalText,
    ) : LegalBlock

    data class Bullets(
        val items: List<LegalText>,
    ) : LegalBlock

    // Why: a highlighted box: the policy's summary or the terms' acknowledgment, with one paragraph or one list.
    data class Callout(
        val title: LegalText,
        val paragraph: LegalText?,
        val items: List<LegalText>,
    ) : LegalBlock

    /*
     * Why: a table of few columns ("Purpose", "Data", "Legal basis"). On a narrow screen each row reads as a card: its
     * first cell the title, the others under their column's name.
     */
    data class Table(
        val header: List<LegalText>,
        val rows: List<LegalTableRow>,
    ) : LegalBlock {
        // Why: what a row's card lists under its title: each other cell with its column's name, but for the empty ones.
        fun detailsOf(row: LegalTableRow): List<LegalTableDetail> = row.cells
            .drop(1)
            .mapIndexedNotNull { index, cell ->
                LegalTableDetail(
                    label = header.getOrNull(index + 1),
                    text = cell,
                ).takeIf { cell.plain.isNotBlank() }
            }
    }
}
