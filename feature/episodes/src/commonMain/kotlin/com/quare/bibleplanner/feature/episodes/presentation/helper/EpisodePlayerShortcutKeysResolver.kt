package com.quare.bibleplanner.feature.episodes.presentation.helper

import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodePlayerShortcut
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodePlayerShortcutUiModel

/*
 * Why: the keys of each shortcut, from the ones the person changed on this device (by the shortcut's key) over the
 * defaults. A default another shortcut took isn't its own until that one gives it back.
 */
internal class EpisodePlayerShortcutKeysResolver(
    hasOwnVolume: Boolean,
) {
    private val volumeShortcuts = setOf(
        EpisodePlayerShortcut.MUTE,
        EpisodePlayerShortcut.VOLUME_UP,
        EpisodePlayerShortcut.VOLUME_DOWN,
    )
    private val shortcuts = EpisodePlayerShortcut.entries.filter { shortcut ->
        hasOwnVolume || shortcut !in volumeShortcuts
    }
    private val reservedKeys = EpisodePlayerShortcut.entries
        .filterNot(EpisodePlayerShortcut::isEditable)
        .flatMap(EpisodePlayerShortcut::defaultKeys)
        .toSet()

    // Why: with Shift too, which on a reserved key would look like the same one.
    fun isReserved(key: String): Boolean = key.removePrefix(SHIFT_PREFIX) in reservedKeys

    fun resolve(changedKeys: Map<String, List<String>>): List<EpisodePlayerShortcutUiModel> {
        val changes = shortcuts
            .filter(EpisodePlayerShortcut::isEditable)
            .mapNotNull { shortcut -> changedKeys[shortcut.key]?.let { keys -> shortcut to keys } }
            .toMap()
        val takenKeys = changes.values.flatten().toSet()
        return shortcuts.map { shortcut ->
            EpisodePlayerShortcutUiModel(
                shortcut = shortcut,
                keys = changes[shortcut] ?: (shortcut.defaultKeys - takenKeys),
            )
        }
    }

    // Why: previousKey is the one newKey takes the place of, null to fill an empty slot; newKey leaves any other shortcut.
    fun createChange(
        changedKeys: Map<String, List<String>>,
        shortcut: EpisodePlayerShortcut,
        previousKey: String?,
        newKey: String,
    ): Map<String, List<String>> {
        val keys = resolve(changedKeys).find { model -> model.shortcut == shortcut }?.keys.orEmpty()
        val newKeys = if (previousKey in keys) {
            keys.map { key -> if (key == previousKey) newKey else key }
        } else {
            keys + newKey
        }
        val others = (changedKeys - shortcut.key).mapValues { (_, otherKeys) -> otherKeys - newKey }
        val isDefault = newKeys.toSet() == shortcut.defaultKeys.toSet()
        return if (isDefault) others else others + (shortcut.key to newKeys)
    }

    private companion object {
        const val SHIFT_PREFIX = "shift+"
    }
}
