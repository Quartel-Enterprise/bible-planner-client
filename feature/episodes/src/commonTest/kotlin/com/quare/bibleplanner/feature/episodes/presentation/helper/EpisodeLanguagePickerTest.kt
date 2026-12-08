package com.quare.bibleplanner.feature.episodes.presentation.helper

import com.quare.bibleplanner.core.utils.locale.Language
import com.quare.bibleplanner.feature.episodes.episode
import com.quare.bibleplanner.feature.episodes.languageDetails
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

internal class EpisodeLanguagePickerTest {
    private val picker = EpisodeLanguagePicker()

    @Test
    fun `GIVEN an episode recorded in the app language WHEN picking THEN picks the app language`() {
        // Given
        val episode = episode(1)

        // When
        val language = picker.findLanguageOrNull(
            episode = episode,
            appLanguage = Language.PORTUGUESE_BRAZIL,
        )

        // Then
        assertEquals(Language.PORTUGUESE_BRAZIL, language)
    }

    @Test
    fun `GIVEN an episode not recorded in the app language WHEN picking THEN falls back to English`() {
        // Given
        val episode = episode(1)

        // When
        val language = picker.findLanguageOrNull(
            episode = episode,
            appLanguage = Language.SPANISH,
        )

        // Then
        assertEquals(Language.ENGLISH, language)
    }

    @Test
    fun `GIVEN an episode recorded in neither the app language nor English WHEN picking THEN picks the first one`() {
        // Given
        val episode = episode(
            number = 1,
            languages = mapOf(
                Language.SPANISH to languageDetails(
                    title = "Episodio 1",
                    durationSeconds = 600,
                ),
            ),
        )

        // When
        val language = picker.findLanguageOrNull(
            episode = episode,
            appLanguage = Language.PORTUGUESE_BRAZIL,
        )

        // Then
        assertEquals(Language.SPANISH, language)
    }

    @Test
    fun `GIVEN an episode with no language WHEN picking THEN returns null`() {
        // Given
        val episode = episode(
            number = 1,
            languages = emptyMap(),
        )

        // When
        val language = picker.findLanguageOrNull(
            episode = episode,
            appLanguage = Language.ENGLISH,
        )

        // Then
        assertNull(language)
    }

    @Test
    fun `GIVEN an episode heard in English WHEN picking the playback language in Portuguese THEN keeps English`() {
        // Given
        val episode = episode(1)

        // When
        val language = picker.findPlaybackLanguageOrNull(
            episode = episode,
            preferredLanguage = Language.ENGLISH,
            appLanguage = Language.PORTUGUESE_BRAZIL,
        )

        // Then
        assertEquals(Language.ENGLISH, language)
    }

    @Test
    fun `GIVEN a heard language the episode lost WHEN picking the playback language THEN picks the app language`() {
        // Given
        val episode = episode(1)

        // When
        val language = picker.findPlaybackLanguageOrNull(
            episode = episode,
            preferredLanguage = Language.SPANISH,
            appLanguage = Language.PORTUGUESE_BRAZIL,
        )

        // Then
        assertEquals(Language.PORTUGUESE_BRAZIL, language)
    }

    @Test
    fun `GIVEN an episode not heard yet WHEN picking its playback language THEN picks the app language`() {
        // Given
        val episode = episode(1)

        // When
        val language = picker.findPlaybackLanguageOrNull(
            episode = episode,
            preferredLanguage = null,
            appLanguage = Language.PORTUGUESE_BRAZIL,
        )

        // Then
        assertEquals(Language.PORTUGUESE_BRAZIL, language)
    }
}
