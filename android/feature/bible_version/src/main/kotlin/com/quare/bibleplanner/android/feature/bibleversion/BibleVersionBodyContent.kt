package com.quare.bibleplanner.android.feature.bibleversion

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.quare.bibleplanner.android.designsystem.connection.ConnectionFailureContent
import com.quare.bibleplanner.android.designsystem.language.toNameRes
import com.quare.bibleplanner.android.designsystem.list.SegmentedListTitle
import com.quare.bibleplanner.android.designsystem.list.createSegmentedListItemShape
import com.quare.bibleplanner.android.designsystem.list.segmentedListGap
import com.quare.bibleplanner.android.designsystem.search.SearchCorrectionSection
import com.quare.bibleplanner.android.designsystem.sync.SyncAcrossDevicesRow
import com.quare.bibleplanner.core.connection.domain.model.ConnectionFailureCause
import com.quare.bibleplanner.feature.bibleversion.presentation.model.BibleVersionUiEvent
import com.quare.bibleplanner.feature.bibleversion.presentation.model.BibleVersionsUiState

private val horizontalPadding = 16.dp

// Why: the search and the filter stay above the list, which scrolls under them.
@Composable
internal fun BibleVersionBodyContent(
    uiState: BibleVersionsUiState,
    onEvent: (BibleVersionUiEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier) {
        if (uiState is BibleVersionsUiState.Success) {
            BibleVersionSearchRow(
                state = uiState,
                onEvent = onEvent,
                modifier = Modifier.padding(
                    start = horizontalPadding,
                    end = horizontalPadding,
                    top = 8.dp,
                    bottom = 8.dp,
                ),
            )
        }
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
        ) {
            when (uiState) {
                BibleVersionsUiState.Loading -> BibleVersionsLoadingIndicator()

                is BibleVersionsUiState.Error -> BibleVersionsErrorContent(
                    cause = uiState.cause,
                    onRetry = { onEvent(BibleVersionUiEvent.TryToDownloadBibleVersionsAgain) },
                )

                is BibleVersionsUiState.Success -> if (uiState.hasNoResults) {
                    BibleVersionsNoResultsMessage(
                        state = uiState,
                        onClearClick = { onEvent(BibleVersionUiEvent.OnClearFiltersClick) },
                    )
                } else {
                    BibleVersionGroupsList(
                        state = uiState,
                        onEvent = onEvent,
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun BibleVersionsLoadingIndicator() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 32.dp),
        contentAlignment = Alignment.Center,
    ) {
        LoadingIndicator()
    }
}

@Composable
private fun BibleVersionsErrorContent(
    cause: ConnectionFailureCause?,
    onRetry: () -> Unit,
) {
    if (cause != null) {
        ConnectionFailureContent(
            cause = cause,
            subject = stringResource(R.string.bible_version_connection_subject),
            onRetryClick = onRetry,
            modifier = Modifier.fillMaxSize(),
        )
        return
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(
                horizontal = 24.dp,
                vertical = 16.dp,
            ),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = stringResource(R.string.bible_version_load_error),
            style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.Center,
        )
        FilledTonalButton(
            modifier = Modifier.padding(top = 16.dp),
            onClick = onRetry,
        ) {
            Text(text = stringResource(R.string.bible_version_try_again))
        }
    }
}

@Composable
private fun BibleVersionsNoResultsMessage(
    state: BibleVersionsUiState.Success,
    onClearClick: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(
                horizontal = 24.dp,
                vertical = 32.dp,
            ),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = stringResource(R.string.bible_version_no_results_title),
            style = MaterialTheme.typography.titleMedium,
            textAlign = TextAlign.Center,
        )
        Text(
            text = if (state.searchQuery.isBlank()) {
                stringResource(R.string.bible_version_no_results_filters)
            } else {
                stringResource(
                    R.string.bible_version_no_results_query,
                    state.searchQuery.trim(),
                )
            },
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        TextButton(onClick = onClearClick) {
            Text(text = stringResource(R.string.bible_version_clear_filters))
        }
    }
}

@Composable
private fun BibleVersionGroupsList(
    state: BibleVersionsUiState.Success,
    onEvent: (BibleVersionUiEvent) -> Unit,
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .selectableGroup(),
        contentPadding = PaddingValues(
            start = horizontalPadding,
            end = horizontalPadding,
            bottom = 24.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(segmentedListGap),
    ) {
        state.searchCorrection?.let { correction ->
            item(key = "search_correction") {
                SearchCorrectionSection(
                    correction = correction,
                    onSuggestionClick = { suggestion ->
                        onEvent(BibleVersionUiEvent.OnSearchSuggestionClick(suggestion))
                    },
                    modifier = Modifier.padding(bottom = 16.dp),
                )
            }
        }
        item(key = "description") {
            Text(
                text = stringResource(R.string.bible_version_description),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = 8.dp),
            )
        }
        item(key = "sync") {
            SyncAcrossDevicesRow(
                description = stringResource(R.string.bible_version_sync_description),
                isChecked = state.isSyncEnabled,
                isLoggedIn = state.isLoggedIn,
                onToggle = { isOn -> onEvent(BibleVersionUiEvent.SyncToggleClicked(isOn)) },
                onBlockedClick = { onEvent(BibleVersionUiEvent.SyncToggleBlockedClicked) },
            )
        }
        state.groups.forEach { group ->
            item(key = group.language.name) {
                SegmentedListTitle(
                    text = stringResource(group.language.toNameRes()),
                    modifier = Modifier.padding(
                        top = 16.dp,
                        bottom = 8.dp,
                    ),
                )
            }
            itemsIndexed(
                items = group.versions,
                key = { _, bible -> bible.version.id },
            ) { index, bible ->
                BibleVersionItem(
                    model = bible,
                    shape = createSegmentedListItemShape(
                        index = index,
                        count = group.versions.size,
                    ),
                    onEvent = onEvent,
                )
            }
        }
    }
}
