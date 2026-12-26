package com.quare.bibleplanner.windows.bridge.screen.legal

import com.quare.bibleplanner.core.model.legal.LegalPage
import com.quare.bibleplanner.windows.bridge.contract.readContractLines
import kotlinx.datetime.LocalDate
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals

internal class LegalStateTest {
    @Test
    fun `GIVEN a text with a block of each kind WHEN encoding it THEN writes the names the app reads`() {
        // Given
        val state = LegalState(
            page = LegalPage.PRIVACY_POLICY,
            title = "Privacy Policy",
            updated = LocalDate.parse("2026-11-05"),
            blocks = listOf(
                createBlock(
                    kind = LegalBlockKind.Section,
                    text = listOf(createSpan("1. Data")),
                ),
                createBlock(
                    kind = LegalBlockKind.Paragraph,
                    text = listOf(
                        createSpan("See the "),
                        createSpan(
                            text = "terms",
                            isBold = true,
                            link = LegalLinkState(
                                url = null,
                                page = LegalPage.TERMS_OF_SERVICE,
                                anchor = "keep",
                            ),
                        ),
                    ),
                ),
                createBlock(
                    kind = LegalBlockKind.Bullets,
                    lines = listOf(listOf(createSpan("An item"))),
                ),
                createBlock(
                    kind = LegalBlockKind.Callout,
                    text = listOf(createSpan("Summary")),
                    blocks = listOf(
                        createBlock(
                            kind = LegalBlockKind.Heading,
                            text = listOf(createSpan("A heading")),
                        ),
                    ),
                ),
                createBlock(
                    kind = LegalBlockKind.Table,
                    rows = listOf(
                        listOf(listOf(createSpan("Purpose")), listOf(createSpan("Data"))),
                        listOf(listOf(createSpan("Sync")), listOf(createSpan("Email"))),
                    ),
                ),
            ),
            focus = 0,
            hasFailed = false,
        )

        // When
        val json = Json.encodeToString(LegalState.serializer(), state)

        // Then
        assertEquals(readContractLines("legal-state.json").single(), json)
    }
}
