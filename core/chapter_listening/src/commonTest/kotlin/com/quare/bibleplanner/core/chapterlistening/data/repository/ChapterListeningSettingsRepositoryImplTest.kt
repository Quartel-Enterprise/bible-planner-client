package com.quare.bibleplanner.core.chapterlistening.data.repository

import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.preferencesOf
import com.quare.bibleplanner.core.chapterlistening.domain.model.ChapterListeningSettingsModel
import com.quare.bibleplanner.core.provider.datastore.testing.FakePreferencesDataStore
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

internal class ChapterListeningSettingsRepositoryImplTest {
    private val speedKey = floatPreferencesKey("listening_speed")

    private lateinit var dataStore: FakePreferencesDataStore
    private lateinit var repository: ChapterListeningSettingsRepositoryImpl

    @Test
    fun `GIVEN nothing saved WHEN observing THEN reads at normal speed with auto next and word highlight`() = runTest {
        // Given
        prepareScenario()

        // When
        val settings = repository.observe().first()

        // Then
        assertEquals(
            ChapterListeningSettingsModel(
                speed = 1f,
                isAutoNextEnabled = true,
                isWordHighlightEnabled = true,
            ),
            settings,
        )
    }

    @Test
    fun `GIVEN saved choices WHEN observing THEN reads them back`() = runTest {
        // Given
        prepareScenario()

        // When
        repository.setSpeed(1.5f)
        repository.setAutoNextEnabled(false)
        repository.setWordHighlightEnabled(false)

        // Then
        assertEquals(
            ChapterListeningSettingsModel(
                speed = 1.5f,
                isAutoNextEnabled = false,
                isWordHighlightEnabled = false,
            ),
            repository.observe().first(),
        )
    }

    @Test
    fun `GIVEN nothing saved WHEN observing the episode autoplay THEN reads it on`() = runTest {
        // Given
        prepareScenario()

        // When
        val isEnabled = repository.observeEpisodeAutoPlayEnabled().first()

        // Then
        assertTrue(isEnabled)
    }

    @Test
    fun `GIVEN episode autoplay turned off WHEN observing THEN reads it off with chapter auto next on`() = runTest {
        // Given
        prepareScenario()

        // When
        repository.setEpisodeAutoPlayEnabled(false)

        // Then
        assertFalse(repository.observeEpisodeAutoPlayEnabled().first())
        assertTrue(repository.observe().first().isAutoNextEnabled)
    }

    @Test
    fun `GIVEN nothing saved WHEN observing the episode theater mode THEN reads it off`() = runTest {
        // Given
        prepareScenario()

        // When
        val isEnabled = repository.observeEpisodeTheaterModeEnabled().first()

        // Then
        assertFalse(isEnabled)
    }

    @Test
    fun `GIVEN the episode theater mode turned on WHEN observing THEN reads it on`() = runTest {
        // Given
        prepareScenario()

        // When
        repository.setEpisodeTheaterModeEnabled(true)

        // Then
        assertTrue(repository.observeEpisodeTheaterModeEnabled().first())
    }

    @Test
    fun `GIVEN each speed saved before the steps WHEN observing THEN reads it back unchanged`() = runTest {
        // Given
        val legacySpeeds = listOf(0.75f, 1f, 1.25f, 1.5f, 1.75f, 2f)
        val repositories = legacySpeeds.map { saved ->
            ChapterListeningSettingsRepositoryImpl(FakePreferencesDataStore(preferencesOf(speedKey to saved)))
        }

        // When
        val readSpeeds = repositories.map { legacyRepository -> legacyRepository.observe().first().speed }

        // Then
        assertEquals(legacySpeeds, readSpeeds)
    }

    @Test
    fun `GIVEN a saved speed above the range WHEN observing THEN reads the fastest speed`() = runTest {
        // Given
        prepareScenario(initial = preferencesOf(speedKey to 3f))

        // When
        val speed = repository.observe().first().speed

        // Then
        assertEquals(2f, speed)
    }

    @Test
    fun `GIVEN a saved speed below the range WHEN observing THEN reads the slowest speed`() = runTest {
        // Given
        prepareScenario(initial = preferencesOf(speedKey to 0.1f))

        // When
        val speed = repository.observe().first().speed

        // Then
        assertEquals(0.25f, speed)
    }

    @Test
    fun `GIVEN a saved speed off the steps WHEN observing THEN reads the nearest step`() = runTest {
        // Given
        prepareScenario(initial = preferencesOf(speedKey to 1.33f))

        // When
        val speed = repository.observe().first().speed

        // Then
        assertEquals(1.35f, speed)
    }

    @Test
    fun `GIVEN a saved NaN speed WHEN observing THEN reads the default speed`() = runTest {
        // Given
        prepareScenario(initial = preferencesOf(speedKey to Float.NaN))

        // When
        val speed = repository.observe().first().speed

        // Then
        assertEquals(ChapterListeningSettingsModel.DEFAULT_SPEED, speed)
    }

    @Test
    fun `GIVEN a speed off the steps WHEN saving it THEN stores the nearest step`() = runTest {
        // Given
        prepareScenario()

        // When
        repository.setSpeed(1.4499f)

        // Then
        assertEquals(1.45f, dataStore.data.first()[speedKey])
    }

    @Test
    fun `GIVEN a speed below the range WHEN saving it THEN stores the slowest speed`() = runTest {
        // Given
        prepareScenario()

        // When
        repository.setSpeed(0.1f)

        // Then
        assertEquals(0.25f, dataStore.data.first()[speedKey])
    }

    @Test
    fun `GIVEN a speed above the range WHEN saving it THEN stores the fastest speed`() = runTest {
        // Given
        prepareScenario()

        // When
        repository.setSpeed(5f)

        // Then
        assertEquals(2f, dataStore.data.first()[speedKey])
    }

    private fun prepareScenario(initial: Preferences = emptyPreferences()) {
        dataStore = FakePreferencesDataStore(initial)
        repository = ChapterListeningSettingsRepositoryImpl(dataStore)
    }
}
