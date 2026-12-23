package com.quare.bibleplanner.core.installattribution.data.mapper

import com.quare.bibleplanner.core.installattribution.domain.model.InstallCampaign
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class InstallReferrerParserTest {
    private lateinit var parser: InstallReferrerParser

    @Test
    fun `GIVEN a referrer with a click id WHEN parsing THEN returns the click id`() {
        // Given
        prepareScenario()

        // When
        val oppref = parser.parseOppref("oppref=XYZ&utm_source=openai&utm_medium=cpc")

        // Then
        assertEquals(
            expected = "XYZ",
            actual = oppref,
        )
    }

    @Test
    fun `GIVEN an encoded click id WHEN parsing THEN returns it decoded`() {
        // Given
        prepareScenario()

        // When
        val oppref = parser.parseOppref("utm_source=openai&oppref=a%2Bb%3Dc%2Fd")

        // Then
        assertEquals(
            expected = "a+b=c/d",
            actual = oppref,
        )
    }

    @Test
    fun `GIVEN a referrer still encoded as a whole WHEN parsing THEN decodes it before reading the click id`() {
        // Given
        prepareScenario()

        // When
        val oppref = parser.parseOppref("oppref%3DXYZ%26utm_source%3Dopenai")

        // Then
        assertEquals(
            expected = "XYZ",
            actual = oppref,
        )
    }

    @Test
    fun `GIVEN an organic referrer WHEN parsing THEN returns null`() {
        // Given
        prepareScenario()

        // When
        val oppref = parser.parseOppref("utm_source=google-play&utm_medium=organic")

        // Then
        assertNull(oppref)
    }

    @Test
    fun `GIVEN an empty click id WHEN parsing THEN returns null`() {
        // Given
        prepareScenario()

        // When
        val oppref = parser.parseOppref("oppref=&utm_source=openai")

        // Then
        assertNull(oppref)
    }

    @Test
    fun `GIVEN no referrer WHEN parsing THEN returns null`() {
        // Given
        prepareScenario()

        // When
        val missing = parser.parseOppref(null)
        val blank = parser.parseOppref("  ")

        // Then
        assertNull(missing)
        assertNull(blank)
    }

    @Test
    fun `GIVEN a referrer with a campaign WHEN parsing the campaign THEN returns its name and source`() {
        // Given
        prepareScenario()

        // When
        val campaign = parser.parseCampaign(
            "utm_source=download_page&utm_medium=referral&utm_campaign=getsemani-folder",
        )

        // Then
        assertEquals(
            expected = InstallCampaign(
                source = "download_page",
                name = "getsemani-folder",
            ),
            actual = campaign,
        )
    }

    @Test
    fun `GIVEN a referrer still encoded as a whole WHEN parsing the campaign THEN returns its name and source`() {
        // Given
        prepareScenario()

        // When
        val campaign = parser.parseCampaign(ENCODED_REFERRER)

        // Then
        assertEquals(
            expected = InstallCampaign(
                source = "download_page",
                name = "getsemani-folder",
            ),
            actual = campaign,
        )
    }

    @Test
    fun `GIVEN a campaign without a source WHEN parsing the campaign THEN returns only its name`() {
        // Given
        prepareScenario()

        // When
        val campaign = parser.parseCampaign("utm_campaign=getsemani-folder")

        // Then
        assertEquals(
            expected = InstallCampaign(
                source = null,
                name = "getsemani-folder",
            ),
            actual = campaign,
        )
    }

    @Test
    fun `GIVEN a campaign with an empty source WHEN parsing the campaign THEN returns only its name`() {
        // Given
        prepareScenario()

        // When
        val campaign = parser.parseCampaign("utm_source=&utm_campaign=getsemani-folder")

        // Then
        assertEquals(
            expected = InstallCampaign(
                source = null,
                name = "getsemani-folder",
            ),
            actual = campaign,
        )
    }

    @Test
    fun `GIVEN a source without a campaign WHEN parsing the campaign THEN has no campaign`() {
        // Given
        prepareScenario()

        // When
        val campaign = parser.parseCampaign("utm_source=download_page&utm_medium=referral")

        // Then
        assertNull(campaign)
    }

    @Test
    fun `GIVEN an empty campaign WHEN parsing the campaign THEN has no campaign`() {
        // Given
        prepareScenario()

        // When
        val campaign = parser.parseCampaign("utm_source=download_page&utm_campaign=")

        // Then
        assertNull(campaign)
    }

    @Test
    fun `GIVEN an organic referrer WHEN parsing the campaign THEN has no campaign`() {
        // Given
        prepareScenario()

        // When
        val campaign = parser.parseCampaign("utm_source=google-play&utm_medium=organic")

        // Then
        assertNull(campaign)
    }

    @Test
    fun `GIVEN no referrer WHEN parsing the campaign THEN has no campaign`() {
        // Given
        prepareScenario()

        // When
        val missing = parser.parseCampaign(null)
        val blank = parser.parseCampaign("  ")

        // Then
        assertNull(missing)
        assertNull(blank)
    }

    @Test
    fun `GIVEN an encoded percent sign and no campaign WHEN parsing the campaign THEN returns null`() {
        // Given
        prepareScenario()

        // When
        val campaign = parser.parseCampaign("utm_source=a%25b&utm_medium=organic")

        // Then
        assertNull(campaign)
    }

    private fun prepareScenario() {
        parser = InstallReferrerParser()
    }

    private companion object {
        const val ENCODED_REFERRER =
            "utm_source%3Ddownload_page%26utm_medium%3Dreferral%26utm_campaign%3Dgetsemani-folder"
    }
}
