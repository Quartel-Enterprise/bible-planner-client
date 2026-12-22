package com.quare.bibleplanner.android.feature.versenote

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.ToggleButtonDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import com.quare.bibleplanner.feature.verse.addnote.presentation.model.VerseNoteInputMode

// Why: the selected side is tonal, since Save is the only filled button of this sheet.
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun VerseNoteInputModeToggle(
    selectedMode: VerseNoteInputMode,
    onModeClick: (VerseNoteInputMode) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
    ) {
        VerseNoteInputMode.entries.forEach { mode ->
            ToggleButton(
                modifier = Modifier
                    .weight(1f)
                    .semantics { role = Role.RadioButton },
                checked = mode == selectedMode,
                // Why: a tap on the side already open changes nothing, and must not count as a change.
                onCheckedChange = { isChecked -> if (isChecked) onModeClick(mode) },
                shapes = when (mode) {
                    VerseNoteInputMode.TEXT -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                    VerseNoteInputMode.HANDWRITING -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                },
                colors = ToggleButtonDefaults.colors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    contentColor = MaterialTheme.colorScheme.onSurface,
                    checkedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                    checkedContentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                ),
            ) {
                Text(
                    text = stringResource(mode.toLabelRes()),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@StringRes
private fun VerseNoteInputMode.toLabelRes(): Int = when (this) {
    VerseNoteInputMode.TEXT -> R.string.verse_note_mode_text
    VerseNoteInputMode.HANDWRITING -> R.string.verse_note_mode_handwriting
}
