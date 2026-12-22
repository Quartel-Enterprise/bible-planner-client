package com.quare.bibleplanner.feature.episodes.presentation.model

import kotlin.test.Test
import kotlin.test.assertEquals

internal class EpisodePlayerShortcutTest {
    @Test
    fun `GIVEN every shortcut WHEN reading the default keys THEN no two shortcuts share a key`() {
        // Given
        val shortcuts = EpisodePlayerShortcut.entries

        // When
        val repeatedKeys = shortcuts
            .flatMap(EpisodePlayerShortcut::defaultKeys)
            .groupingBy { key -> key }
            .eachCount()
            .filterValues { count -> count > 1 }

        // Then
        assertEquals(emptyMap(), repeatedKeys)
    }

    @Test
    fun `GIVEN every shortcut WHEN looking for those without a default key THEN there are none`() {
        // Given
        val shortcuts = EpisodePlayerShortcut.entries

        // When
        val shortcutsWithoutKey = shortcuts.filter { shortcut -> shortcut.defaultKeys.isEmpty() }

        // Then
        assertEquals(emptyList(), shortcutsWithoutKey)
    }

    @Test
    fun `GIVEN every shortcut WHEN looking for those a held key repeats THEN they are the skips and the volume`() {
        // Given
        val shortcuts = EpisodePlayerShortcut.entries

        // When
        val repeatable = shortcuts.filter(EpisodePlayerShortcut::isRepeatable).toSet()

        // Then
        assertEquals(
            setOf(
                EpisodePlayerShortcut.SKIP_BACKWARD_SHORT,
                EpisodePlayerShortcut.SKIP_FORWARD_SHORT,
                EpisodePlayerShortcut.SKIP_BACKWARD,
                EpisodePlayerShortcut.SKIP_FORWARD,
                EpisodePlayerShortcut.VOLUME_UP,
                EpisodePlayerShortcut.VOLUME_DOWN,
            ),
            repeatable,
        )
    }

    @Test
    fun `GIVEN every shortcut WHEN reading how far each skips THEN only the arrows and J and L do`() {
        // Given
        val shortcuts = EpisodePlayerShortcut.entries

        // When
        val skips = shortcuts
            .mapNotNull { shortcut ->
                shortcut.skippedSeconds?.let { seconds -> shortcut.defaultKeys.single() to seconds }
            }.toMap()

        // Then
        assertEquals(
            mapOf(
                "left" to -5,
                "right" to 5,
                "j" to -10,
                "l" to 10,
            ),
            skips,
        )
    }

    @Test
    fun `GIVEN every shortcut WHEN looking for the fixed ones THEN they are the percent the volume and the list`() {
        // Given
        val shortcuts = EpisodePlayerShortcut.entries

        // When
        val fixedShortcuts = shortcuts.filterNot(EpisodePlayerShortcut::isEditable).toSet()

        // Then
        assertEquals(
            setOf(
                EpisodePlayerShortcut.SEEK_TO_PERCENT,
                EpisodePlayerShortcut.VOLUME_UP,
                EpisodePlayerShortcut.VOLUME_DOWN,
                EpisodePlayerShortcut.SHORTCUTS_LIST,
            ),
            fixedShortcuts,
        )
    }

    // Why: the web's list finds the headings by these names.
    @Test
    fun `GIVEN every group WHEN reading its key THEN it is its name in snake case`() {
        // Given
        val groups = EpisodePlayerShortcutGroup.entries

        // When
        val result = groups.map(EpisodePlayerShortcutGroup::key)

        // Then
        assertEquals(
            listOf("playback", "picture_and_sound"),
            result,
        )
    }
}
