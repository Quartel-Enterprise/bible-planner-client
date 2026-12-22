package com.quare.bibleplanner.android.feature.read

import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.IconToggleButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource

@Composable
internal fun StudyPaneToggleButton(
    isOpen: Boolean,
    onToggle: (Boolean) -> Unit,
) {
    IconToggleButton(
        checked = isOpen,
        onCheckedChange = onToggle,
        colors = IconButtonDefaults.iconToggleButtonColors(
            contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
            checkedContainerColor = MaterialTheme.colorScheme.primaryContainer,
            checkedContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        ),
    ) {
        Icon(
            painter = painterResource(R.drawable.read_side_panel),
            contentDescription = stringResource(R.string.read_side_panel),
        )
    }
}
