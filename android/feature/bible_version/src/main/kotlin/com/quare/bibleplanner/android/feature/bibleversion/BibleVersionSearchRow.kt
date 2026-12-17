package com.quare.bibleplanner.android.feature.bibleversion

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DownloadDone
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material3.DockedSearchBar
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SearchBarDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.quare.bibleplanner.android.designsystem.language.toNameRes
import com.quare.bibleplanner.android.designsystem.text.rememberSyncedTextFieldState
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
    var isMenuOpen by rememberSaveable { mutableStateOf(false) }
    Box {
        val filterIcon: @Composable () -> Unit = {
            Icon(
                imageVector = Icons.Default.FilterList,
                contentDescription = stringResource(R.string.bible_version_filter),
            )
        }
        // Why: the filled button says a filter hides versions while the menu is closed.
        if (state.isFiltering) {
            FilledTonalIconButton(
                onClick = { isMenuOpen = true },
                content = filterIcon,
            )
        } else {
            IconButton(
                onClick = { isMenuOpen = true },
                content = filterIcon,
            )
        }
        DropdownMenu(
            expanded = isMenuOpen,
            onDismissRequest = { isMenuOpen = false },
        ) {
            FilterMenuItem(
                title = stringResource(R.string.bible_version_filter_downloaded),
                icon = Icons.Default.DownloadDone,
                isSelected = state.isDownloadedOnly,
                onClick = { onEvent(BibleVersionUiEvent.OnDownloadedFilterToggle) },
            )
            HorizontalDivider()
            FilterMenuItem(
                title = stringResource(R.string.bible_version_filter_all_languages),
                icon = Icons.Default.Language,
                isSelected = state.selectedLanguage == null,
                onClick = {
                    isMenuOpen = false
                    onEvent(BibleVersionUiEvent.OnLanguageFilterSelect(null))
                },
            )
            state.languageOptions.forEach { language ->
                FilterMenuItem(
                    title = stringResource(language.toNameRes()),
                    icon = Icons.Default.Translate,
                    isSelected = state.selectedLanguage == language,
                    onClick = {
                        isMenuOpen = false
                        onEvent(BibleVersionUiEvent.OnLanguageFilterSelect(language))
                    },
                )
            }
        }
    }
}

@Composable
private fun FilterMenuItem(
    title: String,
    icon: ImageVector,
    isSelected: Boolean,
    onClick: () -> Unit,
) {
    DropdownMenuItem(
        text = { Text(text = title) },
        onClick = onClick,
        leadingIcon = {
            Icon(
                imageVector = icon,
                contentDescription = null,
            )
        },
        trailingIcon = if (isSelected) {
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
