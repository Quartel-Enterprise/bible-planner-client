package com.quare.bibleplanner.feature.episodes.presentation.model

/*
 * Why: what the player's keys do, in the order the list of shortcuts shows them; each platform offers the ones it can
 * do in the layout on screen. defaultKeys name a key by the character it types, so they work on any keyboard layout: a
 * letter in lower case, with "shift+" before it when Shift is held, a digit or a symbol as typed ("?", "<"), or the
 * name of a key that types nothing ("space", "left", "right", "up", "down", "home", "end"). isRepeatable is whether a
 * held key goes on acting.
 */
enum class EpisodePlayerShortcut(
    val group: EpisodePlayerShortcutGroup,
    val defaultKeys: List<String>,
    val isRepeatable: Boolean,
) {
    PLAY_PAUSE(
        group = EpisodePlayerShortcutGroup.PLAYBACK,
        defaultKeys = listOf("space", "k"),
        isRepeatable = false,
    ),
    SKIP_BACKWARD_SHORT(
        group = EpisodePlayerShortcutGroup.PLAYBACK,
        defaultKeys = listOf("left"),
        isRepeatable = true,
    ),
    SKIP_FORWARD_SHORT(
        group = EpisodePlayerShortcutGroup.PLAYBACK,
        defaultKeys = listOf("right"),
        isRepeatable = true,
    ),
    SKIP_BACKWARD(
        group = EpisodePlayerShortcutGroup.PLAYBACK,
        defaultKeys = listOf("j"),
        isRepeatable = true,
    ),
    SKIP_FORWARD(
        group = EpisodePlayerShortcutGroup.PLAYBACK,
        defaultKeys = listOf("l"),
        isRepeatable = true,
    ),
    SEEK_TO_START(
        group = EpisodePlayerShortcutGroup.PLAYBACK,
        defaultKeys = listOf("home"),
        isRepeatable = false,
    ),
    SEEK_TO_END(
        group = EpisodePlayerShortcutGroup.PLAYBACK,
        defaultKeys = listOf("end"),
        isRepeatable = false,
    ),

    // Why: each digit seeks to its tenth of the episode, "3" to 30%.
    SEEK_TO_PERCENT(
        group = EpisodePlayerShortcutGroup.PLAYBACK,
        defaultKeys = ('0'..'9').map(Char::toString),
        isRepeatable = false,
    ),
    SLOWER(
        group = EpisodePlayerShortcutGroup.PLAYBACK,
        defaultKeys = listOf("<"),
        isRepeatable = false,
    ),
    FASTER(
        group = EpisodePlayerShortcutGroup.PLAYBACK,
        defaultKeys = listOf(">"),
        isRepeatable = false,
    ),
    PREVIOUS_EPISODE(
        group = EpisodePlayerShortcutGroup.PLAYBACK,
        defaultKeys = listOf("shift+p"),
        isRepeatable = false,
    ),
    NEXT_EPISODE(
        group = EpisodePlayerShortcutGroup.PLAYBACK,
        defaultKeys = listOf("shift+n"),
        isRepeatable = false,
    ),
    FULL_SCREEN(
        group = EpisodePlayerShortcutGroup.PICTURE_AND_SOUND,
        defaultKeys = listOf("f"),
        isRepeatable = false,
    ),
    THEATER_MODE(
        group = EpisodePlayerShortcutGroup.PICTURE_AND_SOUND,
        defaultKeys = listOf("t"),
        isRepeatable = false,
    ),
    MINIMIZE(
        group = EpisodePlayerShortcutGroup.PICTURE_AND_SOUND,
        defaultKeys = listOf("i"),
        isRepeatable = false,
    ),
    SUBTITLES(
        group = EpisodePlayerShortcutGroup.PICTURE_AND_SOUND,
        defaultKeys = listOf("c"),
        isRepeatable = false,
    ),
    TRANSCRIPT(
        group = EpisodePlayerShortcutGroup.PICTURE_AND_SOUND,
        defaultKeys = listOf("r"),
        isRepeatable = false,
    ),
    MUTE(
        group = EpisodePlayerShortcutGroup.PICTURE_AND_SOUND,
        defaultKeys = listOf("m"),
        isRepeatable = false,
    ),
    VOLUME_UP(
        group = EpisodePlayerShortcutGroup.PICTURE_AND_SOUND,
        defaultKeys = listOf("up"),
        isRepeatable = true,
    ),
    VOLUME_DOWN(
        group = EpisodePlayerShortcutGroup.PICTURE_AND_SOUND,
        defaultKeys = listOf("down"),
        isRepeatable = true,
    ),
    SHORTCUTS_LIST(
        group = EpisodePlayerShortcutGroup.PICTURE_AND_SOUND,
        defaultKeys = listOf("?"),
        isRepeatable = false,
    ),
    ;

    val key: String
        get() = name.lowercase()

    /*
     * Why: the person can give another key to any shortcut but the ten digits, one line of the list for all of them, the
     * arrows that also scroll the page, and the key that opens the list, so there is always a way back to it.
     */
    val isEditable: Boolean
        get() = this != SEEK_TO_PERCENT && this != VOLUME_UP && this != VOLUME_DOWN && this != SHORTCUTS_LIST

    // Why: how far the key skips, back when negative, which the stage shows too; null for a key that doesn't skip.
    val skippedSeconds: Int?
        get() = when (this) {
            SKIP_BACKWARD_SHORT -> -SHORT_SKIP_SECONDS
            SKIP_FORWARD_SHORT -> SHORT_SKIP_SECONDS
            SKIP_BACKWARD -> -SKIP_SECONDS
            SKIP_FORWARD -> SKIP_SECONDS
            else -> null
        }

    companion object {
        const val SHIFT_KEY_PREFIX = "shift+"
        private const val SHORT_SKIP_SECONDS = 5
        private const val SKIP_SECONDS = 10
    }
}
