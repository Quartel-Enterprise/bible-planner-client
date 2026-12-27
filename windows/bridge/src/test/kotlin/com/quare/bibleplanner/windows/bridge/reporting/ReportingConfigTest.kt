package com.quare.bibleplanner.windows.bridge.reporting

import java.util.Properties
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

internal class ReportingConfigTest {
    @Test
    fun `GIVEN every key WHEN reading the properties THEN gets each value trimmed`() {
        // Given
        val properties = createProperties(
            "measurementId" to " G-TEST ",
            "apiSecret" to "secret\t",
            "sentryDsn" to " http://public@127.0.0.1:9/1",
            "appVersion" to "9.9.9 ",
        )

        // When
        val config = ReportingConfig.from(properties)

        // Then
        assertEquals(
            ReportingConfig(
                measurementId = "G-TEST",
                apiSecret = "secret",
                sentryDsn = "http://public@127.0.0.1:9/1",
                appVersion = "9.9.9",
            ),
            config,
        )
    }

    @Test
    fun `GIVEN no keys WHEN reading the properties THEN every value is blank`() {
        // Given
        val properties = createProperties()

        // When
        val config = ReportingConfig.from(properties)

        // Then
        assertEquals(
            ReportingConfig(
                measurementId = "",
                apiSecret = "",
                sentryDsn = "",
                appVersion = "",
            ),
            config,
        )
    }

    @Test
    fun `GIVEN the file the build writes WHEN reading it THEN gets the version of the app`() {
        // Given
        val versionPattern = Regex("""\d+(\.\d+)+.*""")

        // When
        val appVersion = ReportingConfig.read().appVersion

        // Then
        assertTrue(versionPattern.matches(appVersion), "The version is '$appVersion'")
    }

    private fun createProperties(vararg values: Pair<String, String>): Properties = Properties().apply {
        values.forEach { (key, value) -> setProperty(key, value) }
    }
}
