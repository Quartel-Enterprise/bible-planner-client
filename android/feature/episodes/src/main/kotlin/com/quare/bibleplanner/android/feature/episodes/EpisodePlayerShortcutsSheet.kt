package com.quare.bibleplanner.android.feature.episodes

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.quare.bibleplanner.android.designsystem.sheet.AppModalBottomSheet
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodePlayerShortcut
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodePlayerShortcutGroup
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodePlayerShortcutUiModel

private const val DIGITS_CAP = "0–9"
private val rowMinHeight = 44.dp
private val capMinSize = 28.dp

// Why: only the "?" key opens it, so a phone or a tablet without a keyboard never sees it.
@Composable
internal fun EpisodePlayerShortcutsSheet(
    shortcuts: List<EpisodePlayerShortcutUiModel>,
    onDismiss: () -> Unit,
) {
    AppModalBottomSheet(
        title = stringResource(R.string.episode_player_shortcuts),
        onDismiss = onDismiss,
    ) {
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
            shortcuts.filter { model -> model.shortcut.group == group }.forEach { model -> ShortcutRow(model) }
        }
    }
}

@Composable
private fun ShortcutRow(model: EpisodePlayerShortcutUiModel) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = rowMinHeight)
            .semantics(mergeDescendants = true) {},
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = stringResource(model.shortcut.toNameRes()),
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.weight(1f),
        )
        if (model.shortcut == EpisodePlayerShortcut.SEEK_TO_PERCENT) {
            KeyBox(
                text = DIGITS_CAP,
                spokenText = stringResource(R.string.episode_player_key_digits),
            )
        } else {
            model.keys.forEachIndexed { index, key ->
                if (index > 0) {
                    Text(
                        text = stringResource(R.string.episode_player_key_or),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                KeyRow(key)
            }
        }
    }
}

@Composable
private fun KeyRow(key: String) {
    if (key.startsWith(SHIFT_KEY_PREFIX)) {
        KeyBox(
            text = "Shift",
            spokenText = "Shift",
        )
    }
    val base = key.removePrefix(SHIFT_KEY_PREFIX)
    KeyBox(
        text = when (base) {
            "space" -> stringResource(R.string.episode_player_key_space)
            "left" -> "←"
            "right" -> "→"
            "home" -> "Home"
            "end" -> "End"
            else -> base.uppercase()
        },
        spokenText = when (base) {
            "space" -> stringResource(R.string.episode_player_key_space)
            "left" -> stringResource(R.string.episode_player_key_left)
            "right" -> stringResource(R.string.episode_player_key_right)
            else -> base.uppercase()
        },
    )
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
