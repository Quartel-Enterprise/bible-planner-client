package com.quare.bibleplanner.core.legal.data.parser

import com.quare.bibleplanner.core.legal.domain.model.LegalLink
import com.quare.bibleplanner.core.legal.domain.model.LegalSpan
import com.quare.bibleplanner.core.legal.domain.model.LegalText
import com.quare.bibleplanner.core.model.legal.LegalPage
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull

internal class LegalInlineParserTest {
    @Test
    fun `GIVEN a plain line WHEN parsing THEN it is one run with no bold and no link`() {
        // Given
        val line = "We do not sell your data."

        // When
        val text = LegalInlineParser.parse(line)

        // Then
        assertEquals(LegalText(listOf(span("We do not sell your data."))), text)
    }

    @Test
    fun `GIVEN an empty line WHEN parsing THEN there are no runs`() {
        // Given
        val line = ""

        // When
        val text = LegalInlineParser.parse(line)

        // Then
        assertEquals(LegalText(emptyList()), text)
    }

    @Test
    fun `GIVEN bold words inside a line WHEN parsing THEN only they are bold`() {
        // Given
        val line = "We **never** sell your **personal data**."

        // When
        val text = LegalInlineParser.parse(line)

        // Then
        assertEquals(
            LegalText(
                listOf(
                    span("We "),
                    span(
                        text = "never",
                        isBold = true,
                    ),
                    span(" sell your "),
                    span(
                        text = "personal data",
                        isBold = true,
                    ),
                    span("."),
                ),
            ),
            text,
        )
    }

    @Test
    fun `GIVEN a link inside a line WHEN parsing THEN only its words carry the link`() {
        // Given
        val line = "See the [Terms of Service](/terms) first."

        // When
        val text = LegalInlineParser.parse(line)

        // Then
        assertEquals(
            LegalText(
                listOf(
                    span("See the "),
                    span(
                        text = "Terms of Service",
                        link = LegalLink.Page(
                            page = LegalPage.TERMS_OF_SERVICE,
                            anchor = null,
                        ),
                    ),
                    span(" first."),
                ),
            ),
            text,
        )
    }

    @Test
    fun `GIVEN each way to write the privacy page address WHEN parsing THEN all link to the page in the app`() {
        // Given
        val addresses = listOf(
            "/privacy",
            "https://bibleplanner.app/privacy",
            "https://www.bibleplanner.app/privacy",
        )

        // When
        val links = addresses.map(::linkTo)

        // Then
        val privacy = LegalLink.Page(
            page = LegalPage.PRIVACY_POLICY,
            anchor = null,
        )
        assertEquals(listOf<LegalLink?>(privacy, privacy, privacy), links)
    }

    @Test
    fun `GIVEN an address with a section WHEN parsing THEN the link to the page keeps the section`() {
        // Given
        val addresses = listOf(
            "/terms#accounts-and-sign-in",
            "https://bibleplanner.app/terms#accounts-and-sign-in",
            "https://www.bibleplanner.app/terms#accounts-and-sign-in",
        )

        // When
        val links = addresses.map(::linkTo)

        // Then
        val section = LegalLink.Page(
            page = LegalPage.TERMS_OF_SERVICE,
            anchor = "accounts-and-sign-in",
        )
        assertEquals(listOf<LegalLink?>(section, section, section), links)
    }

    @Test
    fun `GIVEN a link to a section of the page being read WHEN parsing THEN its words are still a link`() {
        // Given
        val address = "#security"

        // When
        val link = linkTo(address)

        // Then
        assertNotNull(link)
    }

    @Test
    fun `GIVEN a web address of another site WHEN parsing THEN the link is external`() {
        // Given
        val address = "https://policies.google.com/privacy?hl=en#intro"

        // When
        val link = linkTo(address)

        // Then
        assertEquals(LegalLink.External("https://policies.google.com/privacy?hl=en#intro"), link)
    }

    @Test
    fun `GIVEN another page of the site WHEN parsing THEN the link is external with its whole address`() {
        // Given
        val address = "https://www.bibleplanner.app/support"

        // When
        val link = linkTo(address)

        // Then
        assertEquals(LegalLink.External("https://www.bibleplanner.app/support"), link)
    }

    @Test
    fun `GIVEN a host that only starts like the site WHEN parsing THEN the link is external`() {
        // Given
        val address = "https://bibleplanner.app.example.com/privacy"

        // When
        val link = linkTo(address)

        // Then
        assertEquals(LegalLink.External("https://bibleplanner.app.example.com/privacy"), link)
    }

    @Test
    fun `GIVEN an email address WHEN parsing THEN the link is external`() {
        // Given
        val address = "mailto:contact@example.com"

        // When
        val link = linkTo(address)

        // Then
        assertEquals(LegalLink.External("mailto:contact@example.com"), link)
    }

    @Test
    fun `GIVEN an address the app can not open WHEN parsing THEN the words stay without a link`() {
        // Given
        val line = "[here](javascript:alert) and [there](/unknown)"

        // When
        val text = LegalInlineParser.parse(line)

        // Then
        assertEquals(
            LegalText(listOf(span("here"), span(" and "), span("there"))),
            text,
        )
    }

    @Test
    fun `GIVEN a bold link WHEN parsing THEN the run is bold and a link`() {
        // Given
        val line = "**[Privacy](/privacy)**"

        // When
        val text = LegalInlineParser.parse(line)

        // Then
        assertEquals(
            LegalText(
                listOf(
                    span(
                        text = "Privacy",
                        isBold = true,
                        link = LegalLink.Page(
                            page = LegalPage.PRIVACY_POLICY,
                            anchor = null,
                        ),
                    ),
                ),
            ),
            text,
        )
    }

    @Test
    fun `GIVEN signs that are no Markdown of the texts WHEN parsing THEN they stay as they were written`() {
        // Given
        val line = "Profile > Privacy options, __oppref, 2 * 3, [brackets] and (parentheses)"

        // When
        val text = LegalInlineParser.parse(line)

        // Then
        assertEquals(LegalText(listOf(span(line))), text)
    }

    private fun linkTo(address: String): LegalLink? = LegalInlineParser
        .parse("[words]($address)")
        .spans
        .single { it.text == "words" }
        .link

    private fun span(
        text: String,
        isBold: Boolean = false,
        link: LegalLink? = null,
    ): LegalSpan = LegalSpan(
        text = text,
        isBold = isBold,
        link = link,
    )
}
