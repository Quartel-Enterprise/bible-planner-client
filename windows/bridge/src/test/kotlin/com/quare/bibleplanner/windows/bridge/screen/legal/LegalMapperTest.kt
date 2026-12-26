package com.quare.bibleplanner.windows.bridge.screen.legal

import com.quare.bibleplanner.core.legal.domain.model.LegalBlock
import com.quare.bibleplanner.core.legal.domain.model.LegalDate
import com.quare.bibleplanner.core.legal.domain.model.LegalDocument
import com.quare.bibleplanner.core.legal.domain.model.LegalLink
import com.quare.bibleplanner.core.legal.domain.model.LegalSpan
import com.quare.bibleplanner.core.legal.domain.model.LegalTableRow
import com.quare.bibleplanner.core.legal.domain.model.LegalText
import com.quare.bibleplanner.core.model.legal.LegalPage
import com.quare.bibleplanner.feature.legal.presentation.model.LegalDocumentUiAction
import com.quare.bibleplanner.feature.legal.presentation.model.LegalDocumentUiEvent
import com.quare.bibleplanner.feature.legal.presentation.model.LegalDocumentUiState
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

internal class LegalMapperTest {
    private val mapper = LegalMapper()
    private val links = listOf(
        LegalLink.External("https://example.com"),
        LegalLink.Page(
            page = LegalPage.TERMS_OF_SERVICE,
            anchor = "keep",
        ),
        LegalLink.Page(
            page = LegalPage.PRIVACY_POLICY,
            anchor = null,
        ),
        LegalLink.Section("security"),
    )
    private val linkStates = listOf(
        LegalLinkState(
            url = "https://example.com",
            page = null,
            anchor = null,
        ),
        LegalLinkState(
            url = null,
            page = LegalPage.TERMS_OF_SERVICE,
            anchor = "keep",
        ),
        LegalLinkState(
            url = null,
            page = LegalPage.PRIVACY_POLICY,
            anchor = null,
        ),
        LegalLinkState(
            url = null,
            page = null,
            anchor = "security",
        ),
    )

    @Test
    fun `GIVEN a text not there yet WHEN mapping the state THEN has only which one it is`() {
        // Given
        val state = state(document = null)

        // When
        val mapped = mapper.mapState(state)

        // Then
        assertEquals(emptyState(hasFailed = false), mapped)
    }

    @Test
    fun `GIVEN a download that failed without a text WHEN mapping the state THEN has failed`() {
        // Given
        val state = state(
            document = null,
            hasLoadFailed = true,
        )

        // When
        val mapped = mapper.mapState(state)

        // Then
        assertEquals(emptyState(hasFailed = true), mapped)
    }

    @Test
    fun `GIVEN a download that failed with a saved text WHEN mapping the state THEN shows the text`() {
        // Given
        val state = state(
            document = document(listOf(LegalBlock.Paragraph(text("A paragraph")))),
            hasLoadFailed = true,
        )

        // When
        val mapped = mapper.mapState(state)

        // Then
        assertEquals(false, mapped.hasFailed)
        assertEquals("Terms of Service", mapped.title)
        assertEquals(1, mapped.blocks.size)
    }

    @Test
    fun `GIVEN a text opened at a section WHEN mapping the state THEN has its title and date and focus`() {
        // Given
        val state = state(
            document = document(emptyList()),
            focusedBlockIndex = 4,
        )

        // When
        val mapped = mapper.mapState(state)

        // Then
        assertEquals(
            LegalState(
                page = LegalPage.TERMS_OF_SERVICE,
                title = "Terms of Service",
                updated = LocalDate.parse("2026-11-05"),
                blocks = emptyList(),
                focus = 4,
                hasFailed = false,
            ),
            mapped,
        )
    }

    @Test
    fun `GIVEN a section and a heading and a paragraph WHEN mapping them THEN each has its text`() {
        // Given
        val blocks = listOf(
            LegalBlock.Section(
                anchor = "data",
                title = text("1. Data"),
            ),
            LegalBlock.Heading(text("A heading")),
            LegalBlock.Paragraph(text("A paragraph")),
        )

        // When
        val mapped = mapBlocks(blocks)

        // Then
        assertEquals(
            listOf(
                createBlock(
                    kind = LegalBlockKind.Section,
                    text = listOf(createSpan("1. Data")),
                ),
                createBlock(
                    kind = LegalBlockKind.Heading,
                    text = listOf(createSpan("A heading")),
                ),
                createBlock(
                    kind = LegalBlockKind.Paragraph,
                    text = listOf(createSpan("A paragraph")),
                ),
            ),
            mapped,
        )
    }

    @Test
    fun `GIVEN bullets WHEN mapping them THEN has a line for each`() {
        // Given
        val bullets = LegalBlock.Bullets(listOf(text("An item"), text("Another item")))

        // When
        val mapped = mapBlocks(listOf(bullets))

        // Then
        assertEquals(
            listOf(
                createBlock(
                    kind = LegalBlockKind.Bullets,
                    lines = listOf(listOf(createSpan("An item")), listOf(createSpan("Another item"))),
                ),
            ),
            mapped,
        )
    }

    @Test
    fun `GIVEN a callout WHEN mapping it THEN has its title and the blocks inside in order`() {
        // Given
        val callout = LegalBlock.Callout(
            title = text("Summary"),
            blocks = listOf(
                LegalBlock.Paragraph(text("A paragraph")),
                LegalBlock.Bullets(listOf(text("An item"))),
            ),
        )

        // When
        val mapped = mapBlocks(listOf(callout))

        // Then
        assertEquals(
            listOf(
                createBlock(
                    kind = LegalBlockKind.Callout,
                    text = listOf(createSpan("Summary")),
                    blocks = listOf(
                        createBlock(
                            kind = LegalBlockKind.Paragraph,
                            text = listOf(createSpan("A paragraph")),
                        ),
                        createBlock(
                            kind = LegalBlockKind.Bullets,
                            lines = listOf(listOf(createSpan("An item"))),
                        ),
                    ),
                ),
            ),
            mapped,
        )
    }

    @Test
    fun `GIVEN a table WHEN mapping it THEN its header is the first row`() {
        // Given
        val table = LegalBlock.Table(
            header = listOf(text("Purpose"), text("Data")),
            rows = listOf(
                LegalTableRow(listOf(text("Sync"), text("Email"))),
                LegalTableRow(listOf(text("Support"), text("Name"))),
            ),
        )

        // When
        val mapped = mapBlocks(listOf(table))

        // Then
        assertEquals(
            listOf(
                createBlock(
                    kind = LegalBlockKind.Table,
                    rows = listOf(
                        listOf(listOf(createSpan("Purpose")), listOf(createSpan("Data"))),
                        listOf(listOf(createSpan("Sync")), listOf(createSpan("Email"))),
                        listOf(listOf(createSpan("Support")), listOf(createSpan("Name"))),
                    ),
                ),
            ),
            mapped,
        )
    }

    @Test
    fun `GIVEN bold runs and each kind of link WHEN mapping a paragraph THEN each run keeps its own`() {
        // Given
        val bold = LegalSpan(
            text = "Bold",
            isBold = true,
            link = null,
        )
        val linked = links.map { link ->
            LegalSpan(
                text = "A link",
                isBold = false,
                link = link,
            )
        }

        // When
        val mapped = mapBlocks(listOf(LegalBlock.Paragraph(LegalText(listOf(bold) + linked))))

        // Then
        val boldState = createSpan(
            text = "Bold",
            isBold = true,
        )
        val linkedStates = linkStates.map { link ->
            createSpan(
                text = "A link",
                link = link,
            )
        }
        assertEquals(listOf(boldState) + linkedStates, mapped.single().text)
    }

    @Test
    fun `GIVEN each kind of link sent back WHEN mapping the event THEN opens the same link`() {
        // Given
        val events = linkStates.map(LegalEvent::OpenLink)

        // When
        val mapped = events.map(mapper::mapEventOrNull)

        // Then
        assertEquals(links.map(LegalDocumentUiEvent::OnLinkClicked), mapped)
    }

    @Test
    fun `GIVEN a link with nothing to open WHEN mapping the event THEN there is none`() {
        // Given
        val event = LegalEvent.OpenLink(
            LegalLinkState(
                url = null,
                page = null,
                anchor = null,
            ),
        )

        // When
        val mapped = mapper.mapEventOrNull(event)

        // Then
        assertNull(mapped)
    }

    @Test
    fun `GIVEN the retry and the back WHEN mapping their events THEN each is its own`() {
        // Given
        val events = listOf(LegalEvent.Retry, LegalEvent.Back)

        // When
        val mapped = events.map(mapper::mapEventOrNull)

        // Then
        assertEquals(
            listOf<LegalDocumentUiEvent?>(LegalDocumentUiEvent.OnRetryClicked, LegalDocumentUiEvent.OnBackClicked),
            mapped,
        )
    }

    @Test
    fun `GIVEN each action WHEN mapping it THEN opens the address or scrolls to the block or to the top`() {
        // Given
        val actions = listOf(
            LegalDocumentUiAction.OpenUrl("https://example.com"),
            LegalDocumentUiAction.ScrollToSection(2),
            LegalDocumentUiAction.ScrollToSection(null),
        )

        // When
        val mapped = actions.map(mapper::mapAction)

        // Then
        assertEquals(
            listOf(
                LegalAction.OpenLink("https://example.com"),
                LegalAction.ScrollTo(2),
                LegalAction.ScrollTo(null),
            ),
            mapped,
        )
    }

    private fun mapBlocks(blocks: List<LegalBlock>): List<LegalBlockState> =
        mapper.mapState(state(document = document(blocks))).blocks

    private fun text(text: String): LegalText = LegalText(
        listOf(
            LegalSpan(
                text = text,
                isBold = false,
                link = null,
            ),
        ),
    )

    private fun document(blocks: List<LegalBlock>): LegalDocument = LegalDocument(
        title = "Terms of Service",
        updated = LegalDate(
            year = 2026,
            month = 11,
            day = 5,
        ),
        blocks = blocks,
    )

    private fun emptyState(hasFailed: Boolean): LegalState = LegalState(
        page = LegalPage.TERMS_OF_SERVICE,
        title = null,
        updated = null,
        blocks = emptyList(),
        focus = null,
        hasFailed = hasFailed,
    )

    private fun state(
        document: LegalDocument?,
        hasLoadFailed: Boolean = false,
        focusedBlockIndex: Int? = null,
    ): LegalDocumentUiState = LegalDocumentUiState(
        page = LegalPage.TERMS_OF_SERVICE,
        document = document,
        hasLoadFailed = hasLoadFailed,
        focusedBlockIndex = focusedBlockIndex,
    )
}
