package com.quare.bibleplanner.feature.episodes.presentation.helper

import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodePlayerShortcut
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodePlayerShortcutUiModel
import kotlin.test.Test
import kotlin.test.assertEquals

internal class EpisodePlayerShortcutKeysResolverTest {
    private val reservedDefaults = ('0'..'9').map(Char::toString) + listOf("up", "down", "?")
    private lateinit var resolver: EpisodePlayerShortcutKeysResolver

    @Test
    fun `GIVEN a player with its own volume WHEN resolving no change THEN lists every shortcut with its defaults`() {
        // Given
        prepareScenario()

        // When
        val shortcuts = resolver.resolve(emptyMap())

        // Then
        assertEquals(
            EpisodePlayerShortcut.entries.map { shortcut ->
                EpisodePlayerShortcutUiModel(
                    shortcut = shortcut,
                    keys = shortcut.defaultKeys,
                )
            },
            shortcuts,
        )
    }

    @Test
    fun `GIVEN a player without its own volume WHEN resolving no change THEN leaves out the mute and the volume`() {
        // Given
        prepareScenario(hasOwnVolume = false)

        // When
        val shortcuts = resolver.resolve(emptyMap())

        // Then
        assertEquals(
            setOf(
                EpisodePlayerShortcut.MUTE,
                EpisodePlayerShortcut.VOLUME_UP,
                EpisodePlayerShortcut.VOLUME_DOWN,
            ),
            EpisodePlayerShortcut.entries.toSet() - shortcuts.map(EpisodePlayerShortcutUiModel::shortcut).toSet(),
        )
    }

    @Test
    fun `GIVEN a default key given to another shortcut WHEN resolving THEN only the one that took it has it`() {
        // Given
        prepareScenario()
        val changedKeys = mapOf("full_screen" to listOf("k"))

        // When
        val shortcuts = resolver.resolve(changedKeys)

        // Then
        assertEquals(listOf("k"), shortcuts.keysOf(EpisodePlayerShortcut.FULL_SCREEN))
        assertEquals(listOf("space"), shortcuts.keysOf(EpisodePlayerShortcut.PLAY_PAUSE))
    }

    @Test
    fun `GIVEN a saved shortcut without keys WHEN resolving THEN it stays in the list with none`() {
        // Given
        prepareScenario()

        // When
        val shortcuts = resolver.resolve(mapOf("full_screen" to emptyList()))

        // Then
        assertEquals(emptyList(), shortcuts.keysOf(EpisodePlayerShortcut.FULL_SCREEN))
    }

    @Test
    fun `GIVEN a saved name this version does not know WHEN resolving THEN its key is not taken`() {
        // Given
        prepareScenario()

        // When
        val shortcuts = resolver.resolve(mapOf("picture_in_picture" to listOf("f")))

        // Then
        assertEquals(resolver.resolve(emptyMap()), shortcuts)
    }

    @Test
    fun `GIVEN a saved mute on a player without its own volume WHEN resolving THEN its key is not taken`() {
        // Given
        prepareScenario(hasOwnVolume = false)

        // When
        val shortcuts = resolver.resolve(mapOf("mute" to listOf("f")))

        // Then
        assertEquals(resolver.resolve(emptyMap()), shortcuts)
    }

    @Test
    fun `GIVEN saved keys of a shortcut that cannot change WHEN resolving THEN ignores them`() {
        // Given
        prepareScenario()

        // When
        val shortcuts = resolver.resolve(mapOf("shortcuts_list" to listOf("f")))

        // Then
        assertEquals(resolver.resolve(emptyMap()), shortcuts)
    }

    @Test
    fun `GIVEN any player WHEN asking for the keys of the fixed shortcuts THEN they are reserved even with Shift`() {
        // Given
        val resolvers = listOf(true, false).map(::EpisodePlayerShortcutKeysResolver)
        val keys = reservedDefaults + reservedDefaults.map { key -> "shift+$key" }

        // When
        val freeKeys = resolvers.map { resolver -> keys.filterNot(resolver::isReserved) }

        // Then
        assertEquals(listOf(emptyList(), emptyList()), freeKeys)
    }

    @Test
    fun `GIVEN any player WHEN asking for the keys of the other shortcuts THEN none is reserved`() {
        // Given
        val resolvers = listOf(true, false).map(::EpisodePlayerShortcutKeysResolver)
        val keys = EpisodePlayerShortcut.entries.flatMap(EpisodePlayerShortcut::defaultKeys) - reservedDefaults.toSet()

        // When
        val reservedKeys = resolvers.map { resolver -> keys.filter(resolver::isReserved) }

        // Then
        assertEquals(listOf(emptyList(), emptyList()), reservedKeys)
    }

    @Test
    fun `GIVEN two default keys WHEN changing the first THEN the new key takes its place`() {
        // Given
        prepareScenario()

        // When
        val changedKeys = resolver.createChange(
            changedKeys = emptyMap(),
            shortcut = EpisodePlayerShortcut.PLAY_PAUSE,
            previousKey = "space",
            newKey = "x",
        )

        // Then
        assertEquals(mapOf("play_pause" to listOf("x", "k")), changedKeys)
    }

    @Test
    fun `GIVEN two default keys WHEN changing the second THEN the new key takes its place`() {
        // Given
        prepareScenario()

        // When
        val changedKeys = resolver.createChange(
            changedKeys = emptyMap(),
            shortcut = EpisodePlayerShortcut.PLAY_PAUSE,
            previousKey = "k",
            newKey = "x",
        )

        // Then
        assertEquals(mapOf("play_pause" to listOf("space", "x")), changedKeys)
    }

    @Test
    fun `GIVEN a default key taken WHEN filling the empty slot THEN adds the new key to the one left`() {
        // Given
        prepareScenario()

        // When
        val changedKeys = resolver.createChange(
            changedKeys = mapOf("full_screen" to listOf("k")),
            shortcut = EpisodePlayerShortcut.PLAY_PAUSE,
            previousKey = null,
            newKey = "x",
        )

        // Then
        assertEquals(
            mapOf(
                "full_screen" to listOf("k"),
                "play_pause" to listOf("space", "x"),
            ),
            changedKeys,
        )
    }

    @Test
    fun `GIVEN a changed shortcut WHEN giving its default back THEN keeps only the changes of the others`() {
        // Given
        prepareScenario()

        // When
        val changedKeys = resolver.createChange(
            changedKeys = mapOf(
                "full_screen" to listOf("x"),
                "subtitles" to listOf("s"),
            ),
            shortcut = EpisodePlayerShortcut.FULL_SCREEN,
            previousKey = "x",
            newKey = "f",
        )

        // Then
        assertEquals(mapOf("subtitles" to listOf("s")), changedKeys)
    }

    @Test
    fun `GIVEN the two default keys in the other order WHEN the last one is back THEN leaves no change`() {
        // Given
        prepareScenario()

        // When
        val changedKeys = resolver.createChange(
            changedKeys = mapOf("play_pause" to listOf("k", "x")),
            shortcut = EpisodePlayerShortcut.PLAY_PAUSE,
            previousKey = "x",
            newKey = "space",
        )

        // Then
        assertEquals(emptyMap(), changedKeys)
    }

    @Test
    fun `GIVEN a key another shortcut was changed to WHEN taking it THEN the other keeps only its other key`() {
        // Given
        prepareScenario()

        // When
        val changedKeys = resolver.createChange(
            changedKeys = mapOf("play_pause" to listOf("space", "x")),
            shortcut = EpisodePlayerShortcut.FULL_SCREEN,
            previousKey = "f",
            newKey = "x",
        )

        // Then
        assertEquals(
            mapOf(
                "play_pause" to listOf("space"),
                "full_screen" to listOf("x"),
            ),
            changedKeys,
        )
    }

    private fun List<EpisodePlayerShortcutUiModel>.keysOf(shortcut: EpisodePlayerShortcut): List<String> =
        first { model -> model.shortcut == shortcut }.keys

    private fun prepareScenario(hasOwnVolume: Boolean = true) {
        resolver = EpisodePlayerShortcutKeysResolver(hasOwnVolume)
    }
}
