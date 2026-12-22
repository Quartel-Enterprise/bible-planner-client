package com.quare.bibleplanner.core.chapterlistening.data.repository

import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.preferencesOf
import com.quare.bibleplanner.core.chapterlistening.domain.model.ChapterListeningSettingsModel
import com.quare.bibleplanner.core.provider.datastore.testing.FakePreferencesDataStore
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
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
    fun `GIVEN nothing saved WHEN observing the episode shortcut keys THEN reads none`() = runTest {
        // Given
        prepareScenario()

        // When
        val keys = repository.observeEpisodeShortcutKeys().first()

        // Then
        assertEquals(emptyMap(), keys)
    }

    @Test
    fun `GIVEN several shortcuts with several keys WHEN saving them THEN reads each with its keys in order`() =
        runTest {
            // Given
            prepareScenario()
            val keys = mapOf(
                "play_pause" to listOf("space", "k", "a"),
                "full_screen" to listOf("z", "f"),
                "next_episode" to listOf("shift+n"),
            )

            // When
            repository.setEpisodeShortcutKeys(keys)

            // Then
            assertEquals(keys, repository.observeEpisodeShortcutKeys().first())
        }

    @Test
    fun `GIVEN the same keys in another order WHEN saving them THEN reads the new order`() = runTest {
        // Given
        prepareScenario()
        repository.setEpisodeShortcutKeys(mapOf("play_pause" to listOf("space", "k")))
        val reordered = mapOf("play_pause" to listOf("k", "space"))

        // When
        repository.setEpisodeShortcutKeys(reordered)

        // Then
        assertEquals(reordered, repository.observeEpisodeShortcutKeys().first())
    }

    @Test
    fun `GIVEN keys that are symbols or accented letters WHEN saving them THEN reads them back unchanged`() = runTest {
        // Given
        prepareScenario()
        val keys = mapOf(
            "slower" to listOf("<", ","),
            "faster" to listOf(">", "."),
            "show_shortcuts" to listOf("/", "?", "shift+/"),
            "mute" to listOf("ç", "=", "+", ";", ":", "|", "\\", "\""),
        )

        // When
        repository.setEpisodeShortcutKeys(keys)

        // Then
        assertEquals(keys, repository.observeEpisodeShortcutKeys().first())
    }

    @Test
    fun `GIVEN a shortcut left without a key WHEN saving it THEN reads it back with no key`() = runTest {
        // Given
        prepareScenario()
        val keys = mapOf(
            "mute" to emptyList(),
            "full_screen" to listOf("m"),
        )

        // When
        repository.setEpisodeShortcutKeys(keys)

        // Then
        assertEquals(keys, repository.observeEpisodeShortcutKeys().first())
    }

    @Test
    fun `GIVEN saved shortcut keys WHEN saving without one of the shortcuts THEN that shortcut is gone`() = runTest {
        // Given
        prepareScenario()
        repository.setEpisodeShortcutKeys(
            mapOf(
                "play_pause" to listOf("p"),
                "full_screen" to listOf("z"),
            ),
        )
        val remaining = mapOf("full_screen" to listOf("x"))

        // When
        repository.setEpisodeShortcutKeys(remaining)

        // Then
        assertEquals(remaining, repository.observeEpisodeShortcutKeys().first())
    }

    @Test
    fun `GIVEN saved shortcut keys WHEN saving an empty map THEN reads none`() = runTest {
        // Given
        prepareScenario()
        repository.setEpisodeShortcutKeys(mapOf("play_pause" to listOf("p")))

        // When
        repository.setEpisodeShortcutKeys(emptyMap())

        // Then
        assertEquals(emptyMap(), repository.observeEpisodeShortcutKeys().first())
    }

    @Test
    fun `GIVEN someone observing the episode shortcut keys WHEN saving new ones THEN emits them`() = runTest {
        // Given
        prepareScenario()
        val keys = mapOf("play_pause" to listOf("p"))
        val emissions = mutableListOf<Map<String, List<String>>>()
        backgroundScope.launch { repository.observeEpisodeShortcutKeys().collect { emissions += it } }
        runCurrent()

        // When
        repository.setEpisodeShortcutKeys(keys)
        runCurrent()

        // Then
        assertEquals(listOf(emptyMap(), keys), emissions)
    }

    @Test
    fun `GIVEN someone observing the episode shortcut keys WHEN another setting changes THEN emits nothing new`() =
        runTest {
            // Given
            prepareScenario()
            val keys = mapOf("play_pause" to listOf("p"))
            repository.setEpisodeShortcutKeys(keys)
            val emissions = mutableListOf<Map<String, List<String>>>()
            backgroundScope.launch { repository.observeEpisodeShortcutKeys().collect { emissions += it } }
            runCurrent()

            // When
            repository.setEpisodeAutoPlayEnabled(false)
            runCurrent()

            // Then
            assertEquals(listOf(keys), emissions)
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
