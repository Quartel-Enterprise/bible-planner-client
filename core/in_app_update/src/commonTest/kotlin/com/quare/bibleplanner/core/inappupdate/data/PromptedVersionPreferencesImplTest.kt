package com.quare.bibleplanner.core.inappupdate.data

import androidx.datastore.preferences.core.emptyPreferences
import com.quare.bibleplanner.core.inappupdate.domain.model.PromptedVersionModel
import com.quare.bibleplanner.core.provider.datastore.testing.FakePreferencesDataStore
import kotlinx.coroutines.test.runTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

internal class PromptedVersionPreferencesImplTest {
    private val firstPrompt = PromptedVersionModel(
        versionId = "2.17.0",
        promptCount = 1,
    )
    private lateinit var dataStore: FakePreferencesDataStore
    private lateinit var preferences: PromptedVersionPreferencesImpl

    @BeforeTest
    fun setUp() {
        dataStore = FakePreferencesDataStore(emptyPreferences())
        preferences = PromptedVersionPreferencesImpl(dataStore)
    }

    @Test
    fun `GIVEN no version was ever prompted WHEN reading the prompted version THEN returns null`() = runTest {
        // When
        val promptedVersion = preferences.getPromptedVersion()

        // Then
        assertNull(promptedVersion)
    }

    @Test
    fun `GIVEN only the last prompt time of the previous app version WHEN reading THEN returns null`() = runTest {
        // Given
        UpdatePromptPreferencesImpl(dataStore).setLastPromptedAt(PROMPTED_AT)

        // When
        val promptedVersion = preferences.getPromptedVersion()

        // Then
        assertNull(promptedVersion)
    }

    @Test
    fun `GIVEN a stored version WHEN the app is killed and reads it again THEN returns it with its count`() = runTest {
        // Given
        preferences.setPromptedVersion(firstPrompt)
        val preferencesOfNewProcess = PromptedVersionPreferencesImpl(dataStore)

        // When
        val promptedVersion = preferencesOfNewProcess.getPromptedVersion()

        // Then
        assertEquals(firstPrompt, promptedVersion)
    }

    @Test
    fun `GIVEN a stored version WHEN storing another one THEN replaces both the version and its count`() = runTest {
        // Given
        preferences.setPromptedVersion(firstPrompt.copy(promptCount = 4))
        val newerVersion = PromptedVersionModel(
            versionId = "2.18.0",
            promptCount = 1,
        )

        // When
        preferences.setPromptedVersion(newerVersion)

        // Then
        assertEquals(newerVersion, preferences.getPromptedVersion())
    }

    @Test
    fun `GIVEN a stored prompt time WHEN storing the prompted version THEN keeps the time`() = runTest {
        // Given
        val updatePromptPreferences = UpdatePromptPreferencesImpl(dataStore)
        updatePromptPreferences.setLastPromptedAt(PROMPTED_AT)

        // When
        preferences.setPromptedVersion(firstPrompt)

        // Then
        assertEquals(PROMPTED_AT, updatePromptPreferences.getLastPromptedAt())
    }

    private companion object {
        const val PROMPTED_AT = 1_700_000_000_000L
    }
}
