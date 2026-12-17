package com.quare.bibleplanner.android.designsystem.search

import androidx.compose.foundation.layout.Box
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.SortByAlpha
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import com.quare.bibleplanner.android.designsystem.R
import com.quare.bibleplanner.core.search.presentation.model.NameSortOrder

// Why: the A-Z button every searchable list shows beside its search field, with its menu of name orders.
@Composable
fun ListSortButton(
    sortOrder: NameSortOrder?,
    isMenuVisible: Boolean,
    onToggleMenu: () -> Unit,
    onDismissMenu: () -> Unit,
    onSelect: (NameSortOrder) -> Unit,
) {
    Box {
        ListActionButton(
            icon = Icons.Default.SortByAlpha,
            contentDescription = stringResource(R.string.search_sort),
            isSelected = sortOrder != null,
            onClick = onToggleMenu,
        )
        ListDropdownMenu(
            isExpanded = isMenuVisible,
            onDismissRequest = onDismissMenu,
            options = NameSortOrder.entries.map { order ->
                ListMenuOption(
                    title = stringResource(order.toLabelRes()),
                    icon = order.toIcon(),
                    isSelected = sortOrder == order,
                    onClick = { onSelect(order) },
                )
            },
        )
    }
}

private fun NameSortOrder.toLabelRes(): Int = when (this) {
    NameSortOrder.AlphabeticalAscending -> R.string.search_sort_alphabetical_ascending
    NameSortOrder.AlphabeticalDescending -> R.string.search_sort_alphabetical_descending
}

private fun NameSortOrder.toIcon(): ImageVector = when (this) {
    NameSortOrder.AlphabeticalAscending -> Icons.Default.ArrowUpward
    NameSortOrder.AlphabeticalDescending -> Icons.Default.ArrowDownward
}
