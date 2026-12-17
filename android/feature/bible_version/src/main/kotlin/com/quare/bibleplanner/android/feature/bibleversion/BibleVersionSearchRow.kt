package com.quare.bibleplanner.android.feature.bibleversion

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DownloadDone
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material3.DockedSearchBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SearchBarDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.quare.bibleplanner.android.designsystem.language.toNameRes
import com.quare.bibleplanner.android.designsystem.search.ListFilterButton
import com.quare.bibleplanner.android.designsystem.search.ListMenuGroup
import com.quare.bibleplanner.android.designsystem.search.ListMenuOption
import com.quare.bibleplanner.android.designsystem.text.rememberSyncedTextFieldState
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BibleVersionSearchField(
    query: String,
    onEvent: (BibleVersionUiEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    // Why: the field keeps what is typed and the ViewModel follows it, which also clears it from "Clear filters".
    val synced = rememberSyncedTextFieldState(
        value = query,
        onValueChange = { onEvent(BibleVersionUiEvent.OnSearchQueryChange(it)) },
    )
    DockedSearchBar(
        inputField = {
            SearchBarDefaults.InputField(
                state = synced.textFieldState,
                onSearch = {},
                expanded = false,
                onExpandedChange = {},
                placeholder = {
                    Text(
                        text = stringResource(R.string.bible_version_search),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = null,
                    )
                },
                trailingIcon = {
                    if (synced.textFieldState.text.isNotEmpty()) {
                        IconButton(onClick = { onEvent(BibleVersionUiEvent.OnSearchQueryChange("")) }) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = stringResource(R.string.bible_version_clear_search),
                            )
                        }
                    }
                },
            )
        },
        expanded = false,
        onExpandedChange = {},
        modifier = modifier,
        shape = CircleShape,
        colors = SearchBarDefaults.colors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
    ) {}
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
