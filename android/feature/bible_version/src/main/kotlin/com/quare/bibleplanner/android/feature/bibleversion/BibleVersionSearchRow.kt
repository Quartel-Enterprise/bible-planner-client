package com.quare.bibleplanner.android.feature.bibleversion

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DownloadDone
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.quare.bibleplanner.android.designsystem.language.toNameRes
import com.quare.bibleplanner.android.designsystem.search.ListFilterButton
import com.quare.bibleplanner.android.designsystem.search.ListMenuGroup
import com.quare.bibleplanner.android.designsystem.search.ListMenuOption
import com.quare.bibleplanner.android.designsystem.search.ListSearchField
import com.quare.bibleplanner.feature.bibleversion.presentation.model.BibleVersionFilterGroup
import com.quare.bibleplanner.feature.bibleversion.presentation.model.BibleVersionFilterType
import com.quare.bibleplanner.feature.bibleversion.presentation.model.BibleVersionUiEvent
import com.quare.bibleplanner.feature.bibleversion.presentation.model.BibleVersionsUiState

@Composable
internal fun BibleVersionSearchRow(
    state: BibleVersionsUiState.Success,
    onEvent: (BibleVersionUiEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        BibleVersionSearchField(
            query = state.searchQuery,
            onEvent = onEvent,
            modifier = Modifier.weight(1f),
        )
        BibleVersionFilterButton(
            state = state,
            onEvent = onEvent,
        )
    }
}

@Composable
private fun BibleVersionSearchField(
    query: String,
    onEvent: (BibleVersionUiEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    ListSearchField(
        query = query,
        placeholder = stringResource(R.string.bible_version_search),
        isPlaceholderDimmed = false,
        clearContentDescription = stringResource(R.string.bible_version_clear_search),
        onQueryChange = { text -> onEvent(BibleVersionUiEvent.OnSearchQueryChange(text)) },
        onSearch = {},
        onClear = { onEvent(BibleVersionUiEvent.OnSearchQueryChange("")) },
        leadingIcon = {
            Icon(
                imageVector = Icons.Default.Search,
                contentDescription = null,
            )
        },
        emptyTrailingIcon = null,
        modifier = modifier,
    )
}

@Composable
private fun BibleVersionFilterButton(
    state: BibleVersionsUiState.Success,
    onEvent: (BibleVersionUiEvent) -> Unit,
) {
    val groups = state.filterOptions
        .groupBy { option -> option.type.group }
        .map { (group, options) ->
            ListMenuGroup(
                title = group.toTitle(),
                options = options.map { option ->
                    ListMenuOption(
                        title = option.type.toTitle(),
                        icon = option.type.toIcon(),
                        isSelected = option.isSelected,
                        onClick = { onEvent(BibleVersionUiEvent.OnToggleFilter(option.type)) },
                    )
                },
            )
        }
    ListFilterButton(
        isActive = state.isFiltering,
        isMenuVisible = state.isFilterMenuVisible,
        groups = groups,
        onToggleMenu = { onEvent(BibleVersionUiEvent.OnToggleFilterMenu) },
        onDismissMenu = { onEvent(BibleVersionUiEvent.OnDismissFilterMenu) },
    )
}

// Why: Downloaded is a run of its own with no title, above the titled languages.
@Composable
private fun BibleVersionFilterGroup.toTitle(): String? = when (this) {
    BibleVersionFilterGroup.Downloads -> null
    BibleVersionFilterGroup.Language -> stringResource(R.string.bible_version_filter_language)
}

@Composable
private fun BibleVersionFilterType.toTitle(): String = when (this) {
    BibleVersionFilterType.Downloaded -> stringResource(R.string.bible_version_filter_downloaded)
    is BibleVersionFilterType.ByLanguage -> stringResource(language.toNameRes())
}

private fun BibleVersionFilterType.toIcon(): ImageVector = when (this) {
    BibleVersionFilterType.Downloaded -> Icons.Default.DownloadDone
    is BibleVersionFilterType.ByLanguage -> Icons.Default.Translate
}
