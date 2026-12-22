package com.quare.bibleplanner.core.legal.data.parser

import com.quare.bibleplanner.core.legal.domain.model.LegalBlock
import com.quare.bibleplanner.core.legal.domain.model.LegalDate
import com.quare.bibleplanner.core.legal.domain.model.LegalSpan
import com.quare.bibleplanner.core.legal.domain.model.LegalTableRow
import com.quare.bibleplanner.core.legal.domain.model.LegalText
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

internal class LegalDocumentParserImplTest {
    private val parser = LegalDocumentParserImpl()

    @Test
    fun `GIVEN a front matter WHEN parsing THEN reads the title and the date`() {
        // Given
        val markdown = document(body = "A paragraph.")

        // When
        val document = parser.parse(markdown)

        // Then
        assertEquals("Privacy Policy", document?.title)
        assertEquals(
            LegalDate(
                year = 2026,
                month = 12,
                day = 18,
            ),
            document?.updated,
        )
    }

    @Test
    fun `GIVEN a title with a colon WHEN parsing THEN keeps the whole title`() {
        // Given
        val markdown = "---\ntitle: Privacy: what we keep\nupdated: 2026-12-18\n---\n\nA paragraph."

        // When
        val document = parser.parse(markdown)

        // Then
        assertEquals("Privacy: what we keep", document?.title)
    }

    @Test
    fun `GIVEN quoted values in the front matter WHEN parsing THEN reads them without the quotes`() {
        // Given
        val markdown = "---\ntitle: \"Privacy Policy\"\nupdated: '2026-12-18'\n---\n\nA paragraph."

        // When
        val document = parser.parse(markdown)

        // Then
        assertEquals("Privacy Policy", document?.title)
        assertEquals(18, document?.updated?.day)
    }

    @Test
    fun `GIVEN a byte order mark and Windows line ends WHEN parsing THEN reads the same document`() {
        // Given
        val markdown = document(body = "## 1. Scope {#scope}\n\nA paragraph.\n\n- An item")
        val sameFromWindows = "\uFEFF" + markdown.replace("\n", "\r\n")

        // When
        val document = parser.parse(sameFromWindows)

        // Then
        assertEquals(parser.parse(markdown), document)
        assertEquals(3, document?.blocks?.size)
    }

    @Test
    fun `GIVEN an answer that is no legal text WHEN parsing THEN there is no document`() {
        // Given
        val answers = listOf(
            "",
            " \n\n ",
            "<!DOCTYPE html><html><head><title>Bible Planner</title></head><body></body></html>",
            "## 1. Scope {#scope}\n\nA text without a front matter.",
        )

        // When
        val documents = answers.map(parser::parse)

        // Then
        assertEquals(listOf(null, null, null, null), documents)
    }

    @Test
    fun `GIVEN a front matter that never closes WHEN parsing THEN there is no document`() {
        // Given
        val markdown = "---\ntitle: Privacy Policy\nupdated: 2026-12-18\n\nA paragraph."

        // When
        val document = parser.parse(markdown)

        // Then
        assertNull(document)
    }

    @Test
    fun `GIVEN a front matter without a title WHEN parsing THEN there is no document`() {
        // Given
        val markdowns = listOf(
            "---\nupdated: 2026-12-18\n---\n\nA paragraph.",
            "---\ntitle:\nupdated: 2026-12-18\n---\n\nA paragraph.",
        )

        // When
        val documents = markdowns.map(parser::parse)

        // Then
        assertEquals(listOf(null, null), documents)
    }

    @Test
    fun `GIVEN a front matter without a date WHEN parsing THEN there is no document`() {
        // Given
        val markdown = "---\ntitle: Privacy Policy\n---\n\nA paragraph."

        // When
        val document = parser.parse(markdown)

        // Then
        assertNull(document)
    }

    @Test
    fun `GIVEN dates that do not exist WHEN parsing THEN none gives a document`() {
        // Given
        val dates = listOf(
            "soon",
            "18/12/2026",
            "2026-12",
            "2026-00-10",
            "2026-13-10",
            "2026-12-00",
            "2026-12-32",
            "2026-04-31",
            "2026-02-29",
            "2028-02-30",
            "2100-02-29",
        )

        // When
        val readable = dates.filter { date ->
            parser.parse(
                document(
                    body = "A paragraph.",
                    updated = date,
                ),
            ) != null
        }

        // Then
        assertEquals(emptyList(), readable)
    }

    @Test
    fun `GIVEN the last days of the months WHEN parsing THEN each gives a document`() {
        // Given
        val dates = listOf(
            "2026-12-31",
            "2026-04-30",
            "2026-02-28",
            "2028-02-29",
            "2000-02-29",
        )

        // When
        val readable = dates.filter { date ->
            parser.parse(
                document(
                    body = "A paragraph.",
                    updated = date,
                ),
            ) != null
        }

        // Then
        assertEquals(dates, readable)
    }

    @Test
    fun `GIVEN a section WHEN parsing THEN its number stays in the title and its anchor leaves it`() {
        // Given
        val body = "## 2. Information We Collect {#information-we-collect}"

        // When
        val blocks = parseBlocks(body)

        // Then
        assertEquals(
            listOf<LegalBlock>(
                LegalBlock.Section(
                    anchor = "information-we-collect",
                    title = text("2. Information We Collect"),
                ),
            ),
            blocks,
        )
    }

    @Test
    fun `GIVEN a section without an anchor WHEN parsing THEN its title still shows`() {
        // Given
        val body = "## 2. Information We Collect"

        // When
        val blocks = parseBlocks(body)

        // Then
        assertEquals(
            listOf<LegalBlock>(
                LegalBlock.Section(
                    anchor = "",
                    title = text("2. Information We Collect"),
                ),
            ),
            blocks,
        )
    }

    @Test
    fun `GIVEN a smaller title WHEN parsing THEN it is a heading and not a section`() {
        // Given
        val body = "### 2.1 Account Data (When You Sign In)"

        // When
        val blocks = parseBlocks(body)

        // Then
        assertEquals(
            listOf<LegalBlock>(LegalBlock.Heading(text("2.1 Account Data (When You Sign In)"))),
            blocks,
        )
    }

    @Test
    fun `GIVEN paragraphs with a blank line between them WHEN parsing THEN each is its own block`() {
        // Given
        val body = "The first one.\n\nChange it in Profile > Privacy options, or __oppref."

        // When
        val blocks = parseBlocks(body)

        // Then
        assertEquals(
            listOf<LegalBlock>(
                LegalBlock.Paragraph(text("The first one.")),
                LegalBlock.Paragraph(text("Change it in Profile > Privacy options, or __oppref.")),
            ),
            blocks,
        )
    }

    @Test
    fun `GIVEN a paragraph broken in two lines WHEN parsing THEN it reads as one`() {
        // Given
        val body = "It starts here\nand ends here."

        // When
        val blocks = parseBlocks(body)

        // Then
        assertEquals(
            listOf<LegalBlock>(LegalBlock.Paragraph(text("It starts here and ends here."))),
            blocks,
        )
    }

    @Test
    fun `GIVEN a paragraph that starts in bold WHEN parsing THEN it is a paragraph with a bold run`() {
        // Given
        val body = "**Important:** read it."

        // When
        val blocks = parseBlocks(body)

        // Then
        assertEquals(
            listOf<LegalBlock>(
                LegalBlock.Paragraph(LegalText(listOf(boldSpan("Important:"), span(" read it.")))),
            ),
            blocks,
        )
    }

    @Test
    fun `GIVEN a bullet list WHEN parsing THEN it is one block with every item`() {
        // Given
        val body = "- Name and email\n- Profile photo\n- **Device** model"

        // When
        val blocks = parseBlocks(body)

        // Then
        assertEquals(
            listOf<LegalBlock>(
                LegalBlock.Bullets(
                    listOf(
                        text("Name and email"),
                        text("Profile photo"),
                        LegalText(listOf(boldSpan("Device"), span(" model"))),
                    ),
                ),
            ),
            blocks,
        )
    }

    @Test
    fun `GIVEN list items that go on in the next line WHEN parsing THEN keeps each one whole`() {
        // Given
        val body = "- We keep your data\n  for 30 days\n- Then we\ndelete it\n\nThe end."

        // When
        val blocks = parseBlocks(body)

        // Then
        assertEquals(
            listOf(
                LegalBlock.Bullets(listOf(text("We keep your data for 30 days"), text("Then we delete it"))),
                LegalBlock.Paragraph(text("The end.")),
            ),
            blocks,
        )
    }

    @Test
    fun `GIVEN an empty list item WHEN parsing THEN keeps the items after it`() {
        // Given
        val body = "The list:\n- \n- Photo"

        // When
        val blocks = parseBlocks(body)

        // Then
        assertEquals(
            listOf(
                LegalBlock.Paragraph(text("The list:")),
                LegalBlock.Bullets(listOf(LegalText(emptyList()), text("Photo"))),
            ),
            blocks,
        )
    }

    @Test
    fun `GIVEN a list inside a list WHEN parsing THEN every item is one of the same list`() {
        // Given
        val body = "- Account\n  - Name\n- Photo"

        // When
        val blocks = parseBlocks(body)

        // Then
        assertEquals(
            listOf<LegalBlock>(LegalBlock.Bullets(listOf(text("Account"), text("Name"), text("Photo")))),
            blocks,
        )
    }

    @Test
    fun `GIVEN a callout of paragraphs around a list WHEN parsing THEN keeps their breaks and their order`() {
        // Given
        val body = "> **Summary**\n>\n> First.\n>\n> Second.\n>\n> - An item\n>\n> Third."

        // When
        val blocks = parseBlocks(body)

        // Then
        assertEquals(
            listOf<LegalBlock>(
                LegalBlock.Callout(
                    title = text("Summary"),
                    blocks = listOf(
                        LegalBlock.Paragraph(text("First.")),
                        LegalBlock.Paragraph(text("Second.")),
                        LegalBlock.Bullets(listOf(text("An item"))),
                        LegalBlock.Paragraph(text("Third.")),
                    ),
                ),
            ),
            blocks,
        )
    }

    @Test
    fun `GIVEN a callout with a paragraph WHEN parsing THEN reads its title and its paragraph`() {
        // Given
        val body = "> **20. Acknowledgment**\n>\n> By using the App, you accept these Terms."

        // When
        val blocks = parseBlocks(body)

        // Then
        assertEquals(
            listOf<LegalBlock>(
                LegalBlock.Callout(
                    title = text("20. Acknowledgment"),
                    blocks = listOf(LegalBlock.Paragraph(text("By using the App, you accept these Terms."))),
                ),
            ),
            blocks,
        )
    }

    @Test
    fun `GIVEN a callout title with two bold parts WHEN parsing THEN keeps each part bold`() {
        // Given
        val body = "> **Important**: **read this**"

        // When
        val callout = parseBlocks(body).single() as LegalBlock.Callout

        // Then
        assertEquals(
            listOf("Important" to true, ": " to false, "read this" to true),
            callout.title.spans.map { it.text to it.isBold },
        )
    }

    @Test
    fun `GIVEN a callout with a list WHEN parsing THEN reads its title and its items`() {
        // Given
        val body = "> **Summary**\n>\n> - It works offline\n> - Signing in is optional"

        // When
        val blocks = parseBlocks(body)

        // Then
        assertEquals(
            listOf<LegalBlock>(
                LegalBlock.Callout(
                    title = text("Summary"),
                    blocks = listOf(
                        LegalBlock.Bullets(listOf(text("It works offline"), text("Signing in is optional"))),
                    ),
                ),
            ),
            blocks,
        )
    }

    @Test
    fun `GIVEN a table WHEN parsing THEN reads its header and its rows without the rule between them`() {
        // Given
        val body = "| Purpose | Data |\n| --- | --- |\n| Sync | **Reading** progress |\n| Ads | |"

        // When
        val blocks = parseBlocks(body)

        // Then
        assertEquals(
            listOf<LegalBlock>(
                LegalBlock.Table(
                    header = listOf(text("Purpose"), text("Data")),
                    rows = listOf(
                        LegalTableRow(
                            listOf(text("Sync"), LegalText(listOf(boldSpan("Reading"), span(" progress")))),
                        ),
                        LegalTableRow(listOf(text("Ads"), LegalText(emptyList()))),
                    ),
                ),
            ),
            blocks,
        )
    }

    @Test
    fun `GIVEN a table row with fewer cells than the header WHEN parsing THEN the missing ones are empty`() {
        // Given
        val body = "| Purpose | Data | Legal basis |\n| --- | --- | --- |\n| Sync | Progress |"

        // When
        val blocks = parseBlocks(body)

        // Then
        val row = (blocks.single() as LegalBlock.Table).rows.single()
        assertEquals(listOf("Sync", "Progress", ""), row.cells.map { it.plain })
    }

    @Test
    fun `GIVEN a text with every kind of block WHEN parsing THEN they come in the order of the text`() {
        // Given
        val body =
            """
            ## 1. Scope {#scope}

            ### 1.1 Data

            A paragraph.

            - An item

            | Purpose | Data |
            | --- | --- |
            | Sync | Progress |

            ## 2. Contact {#contact}

            > **Summary**
            >
            > It works offline.
            """.trimIndent()

        // When
        val blocks = parseBlocks(body)

        // Then
        assertEquals(
            listOf("Section", "Heading", "Paragraph", "Bullets", "Table", "Section", "Callout"),
            blocks.map { it::class.simpleName },
        )
    }

    @Test
    fun `GIVEN a construct this version does not know WHEN parsing THEN it reads as plain text`() {
        // Given
        val body = "#### A smaller title\n\n1. A numbered item\n\nThe end."

        // When
        val blocks = parseBlocks(body)

        // Then
        assertEquals(
            listOf<LegalBlock>(
                LegalBlock.Paragraph(text("#### A smaller title")),
                LegalBlock.Paragraph(text("1. A numbered item")),
                LegalBlock.Paragraph(text("The end.")),
            ),
            blocks,
        )
    }

    @Test
    fun `GIVEN only a front matter WHEN parsing THEN the document has no blocks`() {
        // Given
        val markdown = document(body = "")

        // When
        val document = parser.parse(markdown)

        // Then
        assertEquals(emptyList(), document?.blocks)
    }

    private fun parseBlocks(body: String): List<LegalBlock> = parser.parse(document(body))?.blocks.orEmpty()

    private fun document(
        body: String,
        updated: String = "2026-12-18",
    ): String = "---\ntitle: Privacy Policy\nupdated: $updated\n---\n\n$body\n"

    private fun text(value: String): LegalText = LegalText(listOf(span(value)))

    private fun span(value: String): LegalSpan = LegalSpan(
        text = value,
        isBold = false,
        link = null,
    )

    private fun boldSpan(value: String): LegalSpan = LegalSpan(
        text = value,
        isBold = true,
        link = null,
    )
}
