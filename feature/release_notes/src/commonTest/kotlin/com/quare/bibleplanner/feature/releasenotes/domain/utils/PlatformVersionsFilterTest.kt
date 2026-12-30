package com.quare.bibleplanner.feature.releasenotes.domain.utils

import com.quare.bibleplanner.core.provider.platform.Platform
import com.quare.bibleplanner.feature.releasenotes.domain.model.ReleaseNoteModel
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

internal class PlatformVersionsFilterTest {
    private val otherPlatforms = listOf(
        Platform.Android,
        Platform.Ios,
        Platform.Web,
        Platform.Desktop.MacOs,
        Platform.Desktop.Linux,
    )
    private lateinit var versionsFilter: PlatformVersionsFilter

    @Test
    fun `GIVEN Windows WHEN filtering THEN hides its first version and the older ones`() {
        // Given
        prepareScenario(
            platform = Platform.Desktop.Windows,
            firstWindowsVersion = "2.20.0",
        )
        val notes = notesOf("2.21.0", "2.20.1", "2.20.0", "2.19.3", "1.0.0")

        // When
        val filtered = versionsFilter.filter(notes)

        // Then
        assertEquals(notesOf("2.21.0", "2.20.1"), filtered)
    }

    @Test
    fun `GIVEN Windows and versions of different lengths WHEN filtering THEN compares them by their numbers`() {
        // Given
        prepareScenario(
            platform = Platform.Desktop.Windows,
            firstWindowsVersion = "2.9.0",
        )
        val notes = notesOf("10.0.0", "2.10.0", "2.9.0", "2.8.10")

        // When
        val filtered = versionsFilter.filter(notes)

        // Then
        assertEquals(notesOf("10.0.0", "2.10.0"), filtered)
    }

    @Test
    fun `GIVEN Windows and notes in no particular order WHEN filtering THEN keeps their order`() {
        // Given
        prepareScenario(
            platform = Platform.Desktop.Windows,
            firstWindowsVersion = "2.20.0",
        )
        val notes = notesOf("2.21.0", "2.19.0", "2.23.0", "2.20.0", "2.22.0")

        // When
        val filtered = versionsFilter.filter(notes)

        // Then
        assertEquals(notesOf("2.21.0", "2.23.0", "2.22.0"), filtered)
    }

    @Test
    fun `GIVEN Windows with no known first version WHEN filtering THEN shows only what came after the installed one`() {
        // Given
        prepareScenario(
            platform = Platform.Desktop.Windows,
            firstWindowsVersion = null,
        )
        val notes = notesOf("2.21.0", "2.20.0", "1.0.0")

        // When
        val filtered = versionsFilter.filter(notes)

        // Then
        assertEquals(notesOf("2.21.0"), filtered)
    }

    @Test
    fun `GIVEN another platform and a first Windows version WHEN filtering THEN keeps every note`() {
        otherPlatforms.forEach { platform ->
            // Given
            prepareScenario(
                platform = platform,
                firstWindowsVersion = "2.20.0",
            )
            val notes = notesOf("2.19.0", "2.21.0", "2.20.0")

            // When
            val filtered = versionsFilter.filter(notes)

            // Then
            assertEquals(
                expected = notes,
                actual = filtered,
                message = "Notes on $platform",
            )
        }
    }

    @Test
    fun `GIVEN another platform and no version published on Windows WHEN filtering THEN keeps every note`() {
        otherPlatforms.forEach { platform ->
            // Given
            prepareScenario(
                platform = platform,
                firstWindowsVersion = null,
            )
            val notes = notesOf("2.19.0", "2.21.0", "2.20.0")

            // When
            val filtered = versionsFilter.filter(notes)

            // Then
            assertEquals(
                expected = notes,
                actual = filtered,
                message = "Notes on $platform",
            )
        }
    }

    @Test
    fun `GIVEN Windows WHEN asking for the first version THEN only the first and what came before it are`() {
        mapOf(
            "2.19.0" to true,
            "2.20.0" to true,
            "2.20.1" to false,
        ).forEach { (version, expected) ->
            // Given
            prepareScenario(
                platform = Platform.Desktop.Windows,
                firstWindowsVersion = "2.20.0",
                installed = version,
            )

            // When
            val isFirstVersion = versionsFilter.isFirstVersion()

            // Then
            assertEquals(
                expected = expected,
                actual = isFirstVersion,
                message = "With $version installed",
            )
        }
    }

    @Test
    fun `GIVEN Windows with no known first version WHEN asking for the first version THEN the installed one is`() {
        // Given
        prepareScenario(
            platform = Platform.Desktop.Windows,
            firstWindowsVersion = null,
        )

        // When
        val isFirstVersion = versionsFilter.isFirstVersion()

        // Then
        assertTrue(isFirstVersion)
    }

    @Test
    fun `GIVEN another platform WHEN asking for the first version THEN it never is`() {
        otherPlatforms.forEach { platform ->
            // Given
            prepareScenario(
                platform = platform,
                firstWindowsVersion = null,
            )

            // When
            val isFirstVersion = versionsFilter.isFirstVersion()

            // Then
            assertFalse(isFirstVersion, "First version on $platform")
        }
    }

    private fun notesOf(vararg versions: String): List<ReleaseNoteModel> = versions.map { version ->
        ReleaseNoteModel(
            version = version,
            changes = listOf("Change of $version"),
            dateRepresentation = null,
        )
    }

    private fun prepareScenario(
        platform: Platform,
        firstWindowsVersion: String?,
        installed: String = "2.20.0",
    ) {
        versionsFilter = PlatformVersionsFilter(
            platform = platform,
            installed = installed,
            firstWindowsVersion = firstWindowsVersion,
        )
    }
}
