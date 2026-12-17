package com.quare.bibleplanner.android.feature.episodes

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DownloadDone
import androidx.compose.material.icons.filled.HistoryEdu
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Timelapse
import androidx.compose.material3.DockedSearchBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SearchBarDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.coerceAtLeast
import androidx.compose.ui.unit.dp
import com.quare.bibleplanner.android.designsystem.search.ListFilterButton
import com.quare.bibleplanner.android.designsystem.search.ListMenuGroup
import com.quare.bibleplanner.android.designsystem.search.ListMenuOption
import com.quare.bibleplanner.android.designsystem.search.ListSortButton
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeFilterType
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodesUiEvent
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodesUiState
import com.quare.bibleplanner.android.designsystem.R as DesignSystemR

private const val PLACEHOLDER_ALPHA = 0.6f
private val topBarMaxWidth = 800.dp
private val topBarMinTopPadding = 16.dp
private val barSidePadding = 16.dp

// Why: the tab has no title, like Books: the search field is its top bar.
@Composable
internal fun EpisodesTopBar(
    state: EpisodesUiState,
    isScrolled: Boolean,
    isVoiceSearchAvailable: Boolean,
    onEvent: (EpisodesUiEvent) -> Unit,
) {
    val statusBarTop = WindowInsets.safeDrawing
        .only(WindowInsetsSides.Top)
        .asPaddingValues()
        .calculateTopPadding()
    Surface(
        shadowElevation = if (isScrolled) 4.dp else 0.dp,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal)),
            contentAlignment = Alignment.Center,
        ) {
            val loaded = state as? EpisodesUiState.Loaded
            Row(
                modifier = Modifier
                    .widthIn(max = topBarMaxWidth)
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.background)
                    .padding(
                        start = barSidePadding,
                        top = statusBarTop.coerceAtLeast(topBarMinTopPadding),
                        end = barSidePadding,
                        bottom = 8.dp,
                    ),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                EpisodesSearchField(
                    query = loaded?.searchQuery.orEmpty(),
                    isVoiceSearchAvailable = isVoiceSearchAvailable,
                    onEvent = onEvent,
                    modifier = Modifier.weight(1f),
                )
                // Why: the menus only act on a loaded catalog, so a tap while it loads opens nothing later.
                if (loaded != null) {
                    ListSortButton(
                        sortOrder = loaded.sortOrder,
                        isMenuVisible = loaded.isSortMenuVisible,
                        onToggleMenu = { onEvent(EpisodesUiEvent.OnToggleSortMenu) },
                        onDismissMenu = { onEvent(EpisodesUiEvent.OnDismissSortMenu) },
                        onSelect = { order -> onEvent(EpisodesUiEvent.OnSortOrderSelect(order)) },
                    )
                    ListFilterButton(
                        isActive = loaded.filterOptions.any { option -> option.isSelected },
                        isMenuVisible = loaded.isFilterMenuVisible,
                        groups = getFilterGroups().map { (titleRes, types) ->
                            ListMenuGroup(
                                title = stringResource(titleRes),
                                options = loaded
                                    ?.filterOptions
                                    .orEmpty()
                                    .filter { option -> option.type in types }
                                    .map { option ->
                                        ListMenuOption(
                                            title = stringResource(option.type.toLabelRes()),
                                            icon = option.type.toIcon(),
                                            isSelected = option.isSelected,
                                            onClick = { onEvent(EpisodesUiEvent.OnToggleFilter(option.type)) },
                                        )
                                    },
                            )
                        },
                        onToggleMenu = { onEvent(EpisodesUiEvent.OnToggleFilterMenu) },
                        onDismissMenu = { onEvent(EpisodesUiEvent.OnDismissFilterMenu) },
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EpisodesSearchField(
    query: String,
    isVoiceSearchAvailable: Boolean,
    onEvent: (EpisodesUiEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    DockedSearchBar(
        inputField = {
            SearchBarDefaults.InputField(
                query = query,
                onQueryChange = { text -> onEvent(EpisodesUiEvent.OnSearchQueryChange(text)) },
                onSearch = { onEvent(EpisodesUiEvent.OnSearchSubmit) },
                expanded = false,
                onExpandedChange = {},
                placeholder = {
                    Text(
                        text = stringResource(R.string.episodes_search),
                        modifier = Modifier
                            .alpha(PLACEHOLDER_ALPHA)
                            .fillMaxWidth(),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = stringResource(R.string.episodes_search_icon),
                    )
                },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { onEvent(EpisodesUiEvent.OnSearchClear) }) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = stringResource(R.string.episodes_clear_search),
                            )
                        }
                    } else if (isVoiceSearchAvailable) {
                        IconButton(onClick = { onEvent(EpisodesUiEvent.OnVoiceSearchClick) }) {
                            Icon(
                                imageVector = Icons.Default.Mic,
                                contentDescription = stringResource(DesignSystemR.string.search_voice_search),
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

private fun EpisodeFilterType.toLabelRes(): Int = when (this) {
    EpisodeFilterType.OldTestament -> R.string.episodes_filter_old_testament
    EpisodeFilterType.NewTestament -> R.string.episodes_filter_new_testament
    EpisodeFilterType.NotStarted -> R.string.episodes_filter_not_started
    EpisodeFilterType.InProgress -> R.string.episodes_filter_in_progress
    EpisodeFilterType.Completed -> R.string.episodes_filter_completed
    EpisodeFilterType.Downloaded -> R.string.episodes_filter_downloaded
}

private fun EpisodeFilterType.toIcon(): ImageVector = when (this) {
    EpisodeFilterType.OldTestament -> Icons.Default.HistoryEdu
    EpisodeFilterType.NewTestament -> Icons.Default.AutoStories
    EpisodeFilterType.NotStarted -> Icons.Default.RadioButtonUnchecked
    EpisodeFilterType.InProgress -> Icons.Default.Timelapse
    EpisodeFilterType.Completed -> Icons.Default.CheckCircle
    EpisodeFilterType.Downloaded -> Icons.Default.DownloadDone
}

// Why: one testament, one progress and the downloads, each kind under its title, as the ViewModel keeps one of a kind on.
private fun getFilterGroups(): List<Pair<Int, Set<EpisodeFilterType>>> = listOf(
    R.string.episodes_filter_testament to setOf(EpisodeFilterType.OldTestament, EpisodeFilterType.NewTestament),
    R.string.episodes_filter_progress to setOf(
        EpisodeFilterType.NotStarted,
        EpisodeFilterType.InProgress,
        EpisodeFilterType.Completed,
    ),
    R.string.episodes_filter_downloads to setOf(EpisodeFilterType.Downloaded),
)
