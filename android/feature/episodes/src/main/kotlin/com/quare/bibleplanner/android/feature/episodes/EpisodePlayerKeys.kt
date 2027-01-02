package com.quare.bibleplanner.android.feature.episodes

import android.view.KeyCharacterMap
import android.view.KeyEvent
import android.view.KeyboardShortcutGroup
import android.view.KeyboardShortcutInfo
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.focusTarget
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.currentStateAsState
import com.quare.bibleplanner.android.designsystem.player.SkipRun
import com.quare.bibleplanner.core.provider.platform.KeyboardShortcutsHelper
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodePlayerShortcut
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodePlayerShortcut.Companion.SHIFT_KEY_PREFIX
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodePlayerShortcutUiModel
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodePlayerUiState
import org.koin.compose.koinInject
import androidx.compose.ui.input.key.KeyEvent as ComposeKeyEvent

private const val PERCENT_PER_DIGIT = 10
private val namedKeyCodes = mapOf(
    "space" to KeyEvent.KEYCODE_SPACE,
    "left" to KeyEvent.KEYCODE_DPAD_LEFT,
    "right" to KeyEvent.KEYCODE_DPAD_RIGHT,
    "up" to KeyEvent.KEYCODE_DPAD_UP,
    "down" to KeyEvent.KEYCODE_DPAD_DOWN,
    "home" to KeyEvent.KEYCODE_MOVE_HOME,
    "end" to KeyEvent.KEYCODE_MOVE_END,
)

/*
 * Why: the position slider has the arrows as steps of its own, a share of the episode, so a key that skips goes to the
 * player before it.
 */
internal val LocalSkipKeyHandler = compositionLocalOf<(ComposeKeyEvent) -> Boolean> { { false } }

// Why: what the keys are skipping now, which whichever bar shows the position draws over it.
internal val LocalKeySkipRun = compositionLocalOf<SkipRun?> { null }

// Why: theater mode needs two columns, and full screen a video.
internal fun EpisodePlayerUiState.Loaded.getSupportedShortcuts(
    hasTheaterMode: Boolean,
    hasFullScreen: Boolean,
): List<EpisodePlayerShortcutUiModel> = shortcuts.filter { model ->
    when (model.shortcut) {
        EpisodePlayerShortcut.THEATER_MODE -> hasTheaterMode
        EpisodePlayerShortcut.FULL_SCREEN -> hasFullScreen
        else -> true
    }
}

/*
 * Why: the player's keys, on a tablet or a phone with a keyboard. The page holds the keyboard's focus for them, and
 * takes it again whenever nothing inside it has it (a button that left with the controls, a sheet that closed), but
 * only while the page is the one on screen, so a screen opened over it keeps its own. A control focused inside the page
 * gets each key first. shortcuts is empty while the keys aren't the player's, with a sheet or a dialog over it.
 */
@Composable
internal fun EpisodePlayerKeysBox(
    shortcuts: List<EpisodePlayerShortcutUiModel>,
    onPress: (shortcut: EpisodePlayerShortcut, isRepeat: Boolean) -> Unit,
    onPercentPress: (percent: Int) -> Unit,
    onEscape: (() -> Unit)?,
    content: @Composable () -> Unit,
) {
    val lifecycleState by LocalLifecycleOwner.current.lifecycle.currentStateAsState()
    val isEnabled = shortcuts.isNotEmpty() && lifecycleState.isAtLeast(Lifecycle.State.RESUMED)
    val focusRequester = remember { FocusRequester() }
    var isFocusInside by remember { mutableStateOf(false) }
    LaunchedEffect(isEnabled, isFocusInside) {
        if (isEnabled && !isFocusInside) focusRequester.requestFocus()
    }
    if (isEnabled) KeyboardShortcutsHelperEffect(shortcuts)
    val onKey = { event: ComposeKeyEvent, isSkipOnly: Boolean ->
        val name = event.nativeKeyEvent.toShortcutKeyOrNull()
        val shortcut = shortcuts
            .firstOrNull { model -> name in model.keys }
            ?.shortcut
            ?.takeIf { shortcut -> !isSkipOnly || shortcut.skippedSeconds != null }
        val isTaken = isEnabled && name != null && shortcut != null
        // Why: the key's release is taken too, so nothing under the page acts on it.
        if (isTaken && event.type == KeyEventType.KeyDown) {
            val isRepeat = event.nativeKeyEvent.repeatCount > 0
            if (shortcut != EpisodePlayerShortcut.SEEK_TO_PERCENT) {
                onPress(shortcut, isRepeat)
            } else if (!isRepeat) {
                onPercentPress(name.toInt() * PERCENT_PER_DIGIT)
            }
        }
        isTaken
    }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .focusRequester(focusRequester)
            .onFocusChanged { focusState -> isFocusInside = focusState.hasFocus }
            .onEscapeKey(onEscape.takeIf { isEnabled })
            .onKeyEvent { event -> onKey(event, false) }
            .focusTarget(),
    ) {
        CompositionLocalProvider(
            LocalSkipKeyHandler provides { event -> onKey(event, true) },
            content = content,
        )
    }
}

/*
 * Why: a keyboard's Escape isn't the system back on Android, so what it closes has to listen for it. With nothing to
 * close (null) the key goes on.
 */
private fun Modifier.onEscapeKey(onEscape: (() -> Unit)?): Modifier = onKeyEvent { event ->
    val isEscape = onEscape != null && event.key == Key.Escape
    if (isEscape && event.type == KeyEventType.KeyDown && event.nativeKeyEvent.repeatCount == 0) onEscape()
    isEscape
}

/*
 * Why: a key as the shared shortcuts name it (EpisodePlayerShortcut.defaultKeys), by the character it types rather than
 * its place, so "?" and "<" work on any keyboard. Null for one that is never the player's: a command of the system
 * (Ctrl, Alt, Meta), an accent that waits for its letter, or a key like Tab.
 */
internal fun KeyEvent.toShortcutKeyOrNull(): String? {
    if (isCtrlPressed || isMetaPressed) return null
    val prefix = if (isShiftPressed) SHIFT_KEY_PREFIX else ""
    val namedKey = namedKeyCodes.entries.firstOrNull { (_, code) -> code == keyCode }?.key
    val character = unicodeChar
        .takeIf { it > 0 && it and KeyCharacterMap.COMBINING_ACCENT == 0 }
        ?.toChar()
    return when {
        namedKey != null -> (prefix + namedKey).takeUnless { isAltPressed }

        character == null || character.isWhitespace() || character.isISOControl() -> null

        character.isLetter() -> (prefix + character.lowercase()).takeUnless { isAltPressed }

        // Why: some keyboards type a symbol with the right Alt, so it counts as typed.
        else -> character.toString()
    }
}

// Why: the list the system shows on Meta + /, but the digits, which are ten keys for one action.
@Composable
private fun KeyboardShortcutsHelperEffect(shortcuts: List<EpisodePlayerShortcutUiModel>) {
    val helper = koinInject<KeyboardShortcutsHelper>()
    val context = LocalContext.current
    DisposableEffect(helper, context, shortcuts) {
        val group = KeyboardShortcutGroup(
            context.getString(R.string.episode_player_shortcuts_helper),
            shortcuts
                .filter { model -> model.shortcut != EpisodePlayerShortcut.SEEK_TO_PERCENT }
                .mapNotNull { model ->
                    model.keys.firstOrNull()?.toShortcutInfo(context.getString(model.shortcut.toNameRes()))
                },
        )
        helper.add(group)
        onDispose { helper.remove(group) }
    }
}

private fun String.toShortcutInfo(label: String): KeyboardShortcutInfo {
    val base = removePrefix(SHIFT_KEY_PREFIX)
    val modifiers = if (startsWith(SHIFT_KEY_PREFIX)) KeyEvent.META_SHIFT_ON else 0
    val keyCode = namedKeyCodes[base]
    return if (keyCode != null) {
        KeyboardShortcutInfo(label, keyCode, modifiers)
    } else {
        KeyboardShortcutInfo(label, base.first(), modifiers)
    }
}

@StringRes
internal fun EpisodePlayerShortcut.toNameRes(): Int = when (this) {
    EpisodePlayerShortcut.PLAY_PAUSE -> R.string.episode_player_shortcut_play_pause
    EpisodePlayerShortcut.SKIP_BACKWARD_SHORT -> R.string.episode_player_shortcut_skip_backward_short
    EpisodePlayerShortcut.SKIP_FORWARD_SHORT -> R.string.episode_player_shortcut_skip_forward_short
    EpisodePlayerShortcut.SKIP_BACKWARD -> R.string.episode_player_shortcut_skip_backward
    EpisodePlayerShortcut.SKIP_FORWARD -> R.string.episode_player_shortcut_skip_forward
    EpisodePlayerShortcut.SEEK_TO_START -> R.string.episode_player_shortcut_seek_to_start
    EpisodePlayerShortcut.SEEK_TO_END -> R.string.episode_player_shortcut_seek_to_end
    EpisodePlayerShortcut.SEEK_TO_PERCENT -> R.string.episode_player_shortcut_seek_to_percent
    EpisodePlayerShortcut.SLOWER -> R.string.episode_player_speed_slower
    EpisodePlayerShortcut.FASTER -> R.string.episode_player_speed_faster
    EpisodePlayerShortcut.PREVIOUS_EPISODE -> R.string.episode_player_previous_episode
    EpisodePlayerShortcut.NEXT_EPISODE -> R.string.episode_player_next_episode
    EpisodePlayerShortcut.FULL_SCREEN -> R.string.episode_player_full_screen
    EpisodePlayerShortcut.THEATER_MODE -> R.string.episode_player_theater_mode
    EpisodePlayerShortcut.MINIMIZE -> R.string.episode_player_minimize
    EpisodePlayerShortcut.SUBTITLES -> R.string.episode_player_shortcut_subtitles
    EpisodePlayerShortcut.TRANSCRIPT -> R.string.episode_player_transcript
    EpisodePlayerShortcut.MUTE -> R.string.episode_player_shortcut_mute
    EpisodePlayerShortcut.VOLUME_UP -> R.string.episode_player_shortcut_volume_up
    EpisodePlayerShortcut.VOLUME_DOWN -> R.string.episode_player_shortcut_volume_down
    EpisodePlayerShortcut.SHORTCUTS_LIST -> R.string.episode_player_shortcuts
}
