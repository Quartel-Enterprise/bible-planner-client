package com.quare.bibleplanner.android.designsystem.search

import androidx.compose.foundation.layout.Box
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.quare.bibleplanner.android.designsystem.R

// Why: the filter button every searchable list shows beside its search field; each screen names its own options.
@Composable
fun ListFilterButton(
    isActive: Boolean,
    isMenuVisible: Boolean,
    groups: List<ListMenuGroup>,
    onToggleMenu: () -> Unit,
    onDismissMenu: () -> Unit,
) {
    Box {
        ListActionButton(
            icon = Icons.Default.FilterList,
            contentDescription = stringResource(R.string.search_filter),
            isSelected = isActive,
            onClick = onToggleMenu,
        )
        ListGroupedDropdownMenu(
            isExpanded = isMenuVisible,
            onDismissRequest = onDismissMenu,
            groups = groups,
        )
    }
}
