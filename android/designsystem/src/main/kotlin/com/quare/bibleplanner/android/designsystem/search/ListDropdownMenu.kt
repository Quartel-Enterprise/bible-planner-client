package com.quare.bibleplanner.android.designsystem.search

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import com.quare.bibleplanner.android.designsystem.R

private val anchorSpacing = 8.dp
private val groupTitleHorizontalPadding = 16.dp
private val groupTitleVerticalPadding = 8.dp

@Composable
fun ListDropdownMenu(
    isExpanded: Boolean,
    onDismissRequest: () -> Unit,
    options: List<ListMenuOption>,
) {
    ListGroupedDropdownMenu(
        isExpanded = isExpanded,
        onDismissRequest = onDismissRequest,
        groups = listOf(
            ListMenuGroup(
                title = null,
                options = options,
            ),
        ),
    )
}

// Why: a titled group per kind of option, a divider between them, so the menu shows which options exclude each other.
@Composable
fun ListGroupedDropdownMenu(
    isExpanded: Boolean,
    onDismissRequest: () -> Unit,
    groups: List<ListMenuGroup>,
) {
    DropdownMenu(
        expanded = isExpanded,
        onDismissRequest = onDismissRequest,
        offset = DpOffset(
            x = 0.dp,
            y = anchorSpacing,
        ),
    ) {
        groups.filter { group -> group.options.isNotEmpty() }.forEachIndexed { index, group ->
            if (index > 0) HorizontalDivider()
            group.title?.let { title ->
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(
                        horizontal = groupTitleHorizontalPadding,
                        vertical = groupTitleVerticalPadding,
                    ),
                )
            }
            ListMenuSection(group.options)
        }
    }
}

@Composable
private fun ListMenuSection(options: List<ListMenuOption>) {
    options.forEach { option ->
        DropdownMenuItem(
            text = { Text(text = option.title) },
            onClick = option.onClick,
            leadingIcon = {
                Icon(
                    imageVector = option.icon,
                    contentDescription = null,
                )
            },
            trailingIcon = if (option.isSelected) {
                {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = stringResource(R.string.search_selected),
                        tint = MaterialTheme.colorScheme.primary,
                    )
                }
            } else {
                null
            },
        )
    }
}
