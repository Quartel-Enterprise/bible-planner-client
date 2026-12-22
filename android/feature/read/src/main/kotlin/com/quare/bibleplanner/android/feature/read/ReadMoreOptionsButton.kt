package com.quare.bibleplanner.android.feature.read

import androidx.compose.foundation.layout.Box
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.LibraryBooks
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Straighten
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material.icons.filled.TextFormat
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import com.quare.bibleplanner.feature.read.domain.model.ReaderSettingsModel
import com.quare.bibleplanner.feature.read.presentation.model.ReadUiEvent
import com.quare.bibleplanner.feature.read.presentation.model.ReaderMoreOption

@Composable
internal fun ReadMoreOptionsButton(
    settings: ReaderSettingsModel,
    isAppearanceInMenu: Boolean,
    onEvent: (ReadUiEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    var isExpanded by rememberSaveable { mutableStateOf(false) }
    Box(modifier = modifier) {
        IconButton(
            onClick = {
                isExpanded = true
                onEvent(ReadUiEvent.OnMoreOptionsClick)
            },
        ) {
            Icon(
                imageVector = Icons.Default.MoreVert,
                contentDescription = stringResource(R.string.read_more_options),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        DropdownMenu(
            expanded = isExpanded,
            onDismissRequest = { isExpanded = false },
        ) {
            val options = ReaderMoreOption.entries.filter { option ->
                option != ReaderMoreOption.APPEARANCE || isAppearanceInMenu
            }
            options.forEach { option ->
                ReadMoreOptionItem(
                    option = option,
                    isOn = option.getIsOn(settings),
                    onClick = {
                        isExpanded = false
                        onEvent(ReadUiEvent.OnMoreOptionSelect(option))
                    },
                )
            }
        }
    }
}

@Composable
private fun ReadMoreOptionItem(
    option: ReaderMoreOption,
    isOn: Boolean?,
    onClick: () -> Unit,
) {
    DropdownMenuItem(
        modifier = Modifier
            .semantics {
                if (isOn != null) {
                    role = Role.Switch
                    toggleableState = if (isOn) ToggleableState.On else ToggleableState.Off
                }
            },
        text = { Text(text = stringResource(option.getTitleRes())) },
        leadingIcon = {
            Icon(
                imageVector = option.getIcon(),
                contentDescription = null,
            )
        },
        onClick = onClick,
        trailingIcon = if (isOn == true) {
            {
                Icon(
                    imageVector = Icons.Default.Check,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                )
            }
        } else {
            null
        },
    )
}

// Why: only the two reading modes are switches; the other options open a screen and carry no state.
private fun ReaderMoreOption.getIsOn(settings: ReaderSettingsModel): Boolean? = when (this) {
    ReaderMoreOption.APPEARANCE, ReaderMoreOption.ANNOTATIONS, ReaderMoreOption.BIBLE_VERSIONS -> null
    ReaderMoreOption.VERTICAL_READING -> settings.isVerticalReadingEnabled
    ReaderMoreOption.READING_RULER -> settings.isRulerEnabled
}

private fun ReaderMoreOption.getIcon(): ImageVector = when (this) {
    ReaderMoreOption.APPEARANCE -> Icons.Default.TextFormat
    ReaderMoreOption.ANNOTATIONS -> Icons.Default.BookmarkBorder
    ReaderMoreOption.BIBLE_VERSIONS -> Icons.AutoMirrored.Filled.LibraryBooks
    ReaderMoreOption.VERTICAL_READING -> Icons.Default.SwapVert
    ReaderMoreOption.READING_RULER -> Icons.Default.Straighten
}

private fun ReaderMoreOption.getTitleRes(): Int = when (this) {
    ReaderMoreOption.APPEARANCE -> R.string.read_reader_appearance
    ReaderMoreOption.ANNOTATIONS -> R.string.read_more_option_annotations
    ReaderMoreOption.BIBLE_VERSIONS -> R.string.read_manage_bible_versions
    ReaderMoreOption.VERTICAL_READING -> R.string.read_more_option_vertical_reading
    ReaderMoreOption.READING_RULER -> R.string.read_more_option_reading_ruler
}
