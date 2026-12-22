package com.quare.bibleplanner.android.feature.episodes

import android.view.KeyEvent
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.focusTarget
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.quare.bibleplanner.android.designsystem.key.WindowEscapeKeyEffect
import com.quare.bibleplanner.android.designsystem.sheet.AppModalBottomSheet
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodePlayerShortcut
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodePlayerShortcut.Companion.SHIFT_KEY_PREFIX
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodePlayerShortcutEditUiEvent
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodePlayerShortcutEditUiModel
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodePlayerShortcutGroup
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodePlayerShortcutRefusal
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodePlayerShortcutUiModel
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodePlayerUiEvent

private const val DIGITS_CAP = "0–9"
private const val SHIFT_CAP = "Shift"
private val rowMinHeight = 44.dp
private val capMinSize = 28.dp

/*
 * Why: the list of the player's keys, where a key that can change is a button: the next key pressed takes its place. Only
 * a keyboard's "?" and the settings' row, shown with a keyboard connected, open it.
 */
@Composable
internal fun EpisodePlayerShortcutsSheet(
    shortcuts: List<EpisodePlayerShortcutUiModel>,
    edit: EpisodePlayerShortcutEditUiModel?,
    isAnyChanged: Boolean,
    onEvent: (EpisodePlayerUiEvent) -> Unit,
    onDismiss: () -> Unit,
) {
    AppModalBottomSheet(
        title = stringResource(R.string.episode_player_shortcuts),
        subtitle = stringResource(R.string.episode_player_shortcuts_hint),
        onDismiss = onDismiss,
    ) {
        // Why: the last one added hears Escape first, so it ends the change before the sheet, wherever the focus went.
        if (edit != null) {
            WindowEscapeKeyEffect { onEvent(EpisodePlayerShortcutEditUiEvent.OnCancelClick) }
        }
        EpisodePlayerShortcutGroup.entries.forEach { group ->
            Text(
                text = stringResource(group.toNameRes()),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .padding(
                        top = 8.dp,
                        bottom = 4.dp,
                    ).semantics { heading() },
            )
            shortcuts.filter { model -> model.shortcut.group == group }.forEach { model ->
                val rowEdit = edit?.takeIf { it.shortcut == model.shortcut }
                ShortcutRow(
                    model = model,
                    edit = rowEdit,
                    onEvent = onEvent,
                )
                rowEdit?.let { safeEdit ->
                    ShortcutEditMessage(
                        edit = safeEdit,
                        onEvent = onEvent,
                    )
                }
            }
        }
        TextButton(
            onClick = { onEvent(EpisodePlayerShortcutEditUiEvent.OnRestoreDefaultsClick) },
            enabled = isAnyChanged,
            modifier = Modifier
                .align(Alignment.CenterHorizontally)
                .padding(top = 8.dp),
        ) {
            Text(text = stringResource(R.string.episode_player_shortcuts_restore))
        }
    }
}

@Composable
private fun ShortcutRow(
    model: EpisodePlayerShortcutUiModel,
    edit: EpisodePlayerShortcutEditUiModel?,
    onEvent: (EpisodePlayerUiEvent) -> Unit,
) {
    val name = stringResource(model.shortcut.toNameRes())
    // Why: null is a slot whose key another shortcut took.
    val slots = model.keys + List(model.emptySlotCount) { null }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = rowMinHeight)
            .semantics(mergeDescendants = !model.shortcut.isEditable) {},
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = name,
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.weight(1f),
        )
        if (model.shortcut == EpisodePlayerShortcut.SEEK_TO_PERCENT) {
            KeyBox(
                text = DIGITS_CAP,
                spokenText = stringResource(R.string.episode_player_key_digits),
            )
        } else {
            slots.forEachIndexed { index, key ->
                if (index > 0) {
                    Text(
                        text = stringResource(R.string.episode_player_key_or),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                when {
                    !model.shortcut.isEditable -> KeyCapsRow(key)

                    // Why: with two empty slots, only the first one waits for the key.
                    edit != null && index == slots.indexOf(edit.key) -> NewKeyBox(
                        shortcutName = name,
                        isConflict = edit.refusal is EpisodePlayerShortcutRefusal.Conflict,
                        onEvent = onEvent,
                    )

                    else -> EditableKeyButton(
                        shortcutName = name,
                        key = key,
                        onClick = {
                            onEvent(
                                EpisodePlayerShortcutEditUiEvent.OnKeyClick(
                                    shortcut = model.shortcut,
                                    key = key,
                                ),
                            )
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun EditableKeyButton(
    shortcutName: String,
    key: String?,
    onClick: () -> Unit,
) {
    val spokenKey = key?.let { toSpokenKey(it) } ?: stringResource(R.string.episode_player_shortcut_no_key)
    Box(
        modifier = Modifier
            .clip(MaterialTheme.shapes.small)
            .clickable(
                role = Role.Button,
                onClickLabel = stringResource(R.string.episode_player_shortcut_change_key),
                onClick = onClick,
            ).sizeIn(
                minWidth = rowMinHeight,
                minHeight = rowMinHeight,
            ).clearAndSetSemantics { contentDescription = "$shortcutName: $spokenKey" },
        contentAlignment = Alignment.Center,
    ) {
        KeyCapsRow(key)
    }
}

/*
 * Why: the key pressed is read here before anything else in the sheet, so the arrows don't scroll the list and Space
 * doesn't press a button. It takes the keyboard's focus itself, since after a touch nothing in a sheet has it.
 */
@Composable
private fun NewKeyBox(
    shortcutName: String,
    isConflict: Boolean,
    onEvent: (EpisodePlayerUiEvent) -> Unit,
) {
    val focusRequester = remember { FocusRequester() }
    val text = stringResource(R.string.episode_player_shortcut_press_key)
    LaunchedEffect(Unit) { focusRequester.requestFocus() }
    Box(
        modifier = Modifier
            .focusRequester(focusRequester)
            .onPreviewKeyEvent { event ->
                val nativeEvent = event.nativeKeyEvent
                // Why: Tab goes on to the buttons, so the change can be ended from the keyboard.
                if (nativeEvent.isSystem || KeyEvent.isModifierKey(nativeEvent.keyCode) || event.key == Key.Tab) {
                    return@onPreviewKeyEvent false
                }
                if (event.type == KeyEventType.KeyDown && nativeEvent.repeatCount == 0) {
                    onEvent(
                        when {
                            event.key == Key.Escape -> EpisodePlayerShortcutEditUiEvent.OnCancelClick
                            isConflict && event.key == Key.Enter -> EpisodePlayerShortcutEditUiEvent.OnReplaceClick
                            else -> EpisodePlayerShortcutEditUiEvent.OnNewKeyPress(nativeEvent.toShortcutKeyOrNull())
                        },
                    )
                }
                true
            }.focusTarget()
            .background(
                color = MaterialTheme.colorScheme.primaryContainer,
                shape = MaterialTheme.shapes.small,
            ).heightIn(min = capMinSize)
            .padding(horizontal = 12.dp)
            .clearAndSetSemantics {
                contentDescription = "$shortcutName: $text"
                liveRegion = LiveRegionMode.Polite
            },
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onPrimaryContainer,
        )
    }
}

// Why: why the last key wasn't taken, and the way out of the change without a key.
@Composable
private fun ShortcutEditMessage(
    edit: EpisodePlayerShortcutEditUiModel,
    onEvent: (EpisodePlayerUiEvent) -> Unit,
) {
    edit.refusal?.let { refusal ->
        Text(
            text = toText(refusal),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.error,
            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
        )
    }
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.End,
    ) {
        TextButton(onClick = { onEvent(EpisodePlayerShortcutEditUiEvent.OnCancelClick) }) {
            Text(text = stringResource(R.string.episode_player_cancel))
        }
        if (edit.refusal is EpisodePlayerShortcutRefusal.Conflict) {
            TextButton(onClick = { onEvent(EpisodePlayerShortcutEditUiEvent.OnReplaceClick) }) {
                Text(text = stringResource(R.string.episode_player_shortcut_replace))
            }
        }
    }
}

@Composable
private fun toText(refusal: EpisodePlayerShortcutRefusal): String = when (refusal) {
    EpisodePlayerShortcutRefusal.Unsupported -> stringResource(R.string.episode_player_shortcut_unsupported)

    is EpisodePlayerShortcutRefusal.Reserved -> stringResource(
        R.string.episode_player_shortcut_reserved,
        toSpokenKey(refusal.key),
    )

    is EpisodePlayerShortcutRefusal.Conflict -> stringResource(
        R.string.episode_player_shortcut_conflict,
        toSpokenKey(refusal.key),
        stringResource(refusal.shortcut.toNameRes()),
    )
}

// Why: a null key is an empty slot, which says so in the key's place.
@Composable
private fun KeyCapsRow(key: String?) {
    if (key == null) {
        Text(
            text = stringResource(R.string.episode_player_shortcut_no_key),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 8.dp),
        )
        return
    }
    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        if (key.startsWith(SHIFT_KEY_PREFIX)) {
            KeyBox(
                text = SHIFT_CAP,
                spokenText = SHIFT_CAP,
            )
        }
        val base = key.removePrefix(SHIFT_KEY_PREFIX)
        KeyBox(
            text = when (base) {
                "left" -> "←"
                "right" -> "→"
                else -> toSpokenKey(base)
            },
            spokenText = toSpokenKey(base),
        )
    }
}

@Composable
private fun toSpokenKey(key: String): String {
    val base = key.removePrefix(SHIFT_KEY_PREFIX)
    val spokenBase = when (base) {
        "space" -> stringResource(R.string.episode_player_key_space)
        "left" -> stringResource(R.string.episode_player_key_left)
        "right" -> stringResource(R.string.episode_player_key_right)
        "up" -> stringResource(R.string.episode_player_key_up)
        "down" -> stringResource(R.string.episode_player_key_down)
        "home" -> "Home"
        "end" -> "End"
        else -> base.uppercase()
    }
    return if (key == base) spokenBase else "$SHIFT_CAP + $spokenBase"
}

@Composable
private fun KeyBox(
    text: String,
    spokenText: String,
) {
    Box(
        modifier = Modifier
            .background(
                color = MaterialTheme.colorScheme.surfaceContainerHighest,
                shape = MaterialTheme.shapes.small,
            ).defaultMinSize(
                minWidth = capMinSize,
                minHeight = capMinSize,
            ).padding(horizontal = 8.dp)
            .clearAndSetSemantics { contentDescription = spokenText },
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

@StringRes
private fun EpisodePlayerShortcutGroup.toNameRes(): Int = when (this) {
    EpisodePlayerShortcutGroup.PLAYBACK -> R.string.episode_player_shortcuts_playback
    EpisodePlayerShortcutGroup.PICTURE_AND_SOUND -> R.string.episode_player_shortcuts_picture
}
