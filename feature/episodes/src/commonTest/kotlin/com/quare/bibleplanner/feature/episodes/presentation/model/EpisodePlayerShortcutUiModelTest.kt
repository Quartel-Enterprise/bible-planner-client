package com.quare.bibleplanner.feature.episodes.presentation.model

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

internal class EpisodePlayerShortcutUiModelTest {
    private lateinit var model: EpisodePlayerShortcutUiModel

    @Test
    fun `GIVEN the default keys WHEN reading the shortcut THEN it is not changed and has no empty slot`() {
        // Given
        prepareScenario(listOf("space", "k"))

        // When
        val isChanged = model.isChanged

        // Then
        assertFalse(isChanged)
        assertEquals(0, model.emptySlotCount)
    }

    @Test
    fun `GIVEN the default keys in another order WHEN reading the shortcut THEN it is not changed`() {
        // Given
        prepareScenario(listOf("k", "space"))

        // When
        val isChanged = model.isChanged

        // Then
        assertFalse(isChanged)
    }

    @Test
    fun `GIVEN another key in place of a default WHEN reading the shortcut THEN it is changed without empty slot`() {
        // Given
        prepareScenario(listOf("space", "x"))

        // When
        val isChanged = model.isChanged

        // Then
        assertTrue(isChanged)
        assertEquals(0, model.emptySlotCount)
    }

    @Test
    fun `GIVEN one of the two keys taken WHEN reading the shortcut THEN it is changed with one empty slot`() {
        // Given
        prepareScenario(listOf("space"))

        // When
        val isChanged = model.isChanged

        // Then
        assertTrue(isChanged)
        assertEquals(1, model.emptySlotCount)
    }

    @Test
    fun `GIVEN both keys taken WHEN counting the empty slots THEN there are two`() {
        // Given
        prepareScenario(emptyList())

        // When
        val emptySlotCount = model.emptySlotCount

        // Then
        assertEquals(2, emptySlotCount)
    }

    private fun prepareScenario(keys: List<String>) {
        model = EpisodePlayerShortcutUiModel(
            shortcut = EpisodePlayerShortcut.PLAY_PAUSE,
            keys = keys,
        )
    }
}
