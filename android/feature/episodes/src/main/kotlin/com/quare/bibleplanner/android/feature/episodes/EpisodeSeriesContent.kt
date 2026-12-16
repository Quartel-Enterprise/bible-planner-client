package com.quare.bibleplanner.android.feature.episodes

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.GppBad
import androidx.compose.material.icons.filled.SmartDisplay
import androidx.compose.material.icons.outlined.DownloadForOffline
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.quare.bibleplanner.android.designsystem.list.createSegmentedListItemShape
import com.quare.bibleplanner.android.designsystem.list.segmentedListGap
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodePartTitleModel
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeSeriesUiEvent
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeSeriesUiState

private val contentMaxWidth = 800.dp
private val sidePanelContentMaxWidth = 560.dp
private val listSidePadding = 16.dp
private val sectionTopSpacing = 20.dp
private val sectionTitleSpacing = 8.dp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun EpisodeSeriesContent(
    state: EpisodeSeriesUiState,
    isInSidePanel: Boolean,
    onEvent: (EpisodeSeriesUiEvent) -> Unit,
) {
    val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior()
    var isDownloadsSheetOpen by rememberSaveable { mutableStateOf(false) }
    // Why: in a side panel the screen takes the panel's surface instead of painting the window's over it.
    val containerColor = if (isInSidePanel) {
        MaterialTheme.colorScheme.surfaceContainerLowest
    } else {
        MaterialTheme.colorScheme.background
    }
    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        containerColor = containerColor,
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    (state as? EpisodeSeriesUiState.Loaded)?.let { loaded -> Text(text = loaded.bookName) }
                },
                navigationIcon = {
                    EpisodeSeriesNavigationIcon(
                        isInSidePanel = isInSidePanel,
                        onEvent = onEvent,
                    )
                },
                actions = {
                    if ((state as? EpisodeSeriesUiState.Loaded)?.downloads != null) {
                        IconButton(
                            onClick = {
                                onEvent(EpisodeSeriesUiEvent.OnManageDownloadsClick)
                                isDownloadsSheetOpen = true
                            },
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.DownloadForOffline,
                                contentDescription = stringResource(R.string.episodes_downloads),
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = containerColor,
                    scrolledContainerColor = containerColor,
                ),
                scrollBehavior = scrollBehavior,
            )
        },
    ) { innerPadding ->
        val bodyModifier = Modifier
            .padding(innerPadding)
            .fillMaxSize()
        when (state) {
            EpisodeSeriesUiState.Loading -> EpisodesLoadingContent(modifier = bodyModifier)

            is EpisodeSeriesUiState.Failed -> EpisodesMessageContent(
                icon = if (state.isAppCheckRejected) Icons.Default.GppBad else Icons.Default.CloudOff,
                message = stringResource(
                    if (state.isAppCheckRejected) R.string.episodes_app_check_failed else R.string.episodes_failed,
                ),
                onRetryClick = { onEvent(EpisodeSeriesUiEvent.OnRetryClick) },
                modifier = bodyModifier,
            )

            EpisodeSeriesUiState.NotPublished -> EpisodesMessageContent(
                icon = Icons.Default.SmartDisplay,
                message = stringResource(R.string.episodes_not_published),
                modifier = bodyModifier,
            )

            is EpisodeSeriesUiState.Loaded -> EpisodeSeriesList(
                state = state,
                isInSidePanel = isInSidePanel,
                onEvent = onEvent,
                modifier = bodyModifier,
            )
        }
    }
    val downloads = (state as? EpisodeSeriesUiState.Loaded)?.downloads
    if (isDownloadsSheetOpen && downloads != null) {
        EpisodeDownloadsSheet(
            downloads = downloads,
            onEvent = onEvent,
            onDismiss = { isDownloadsSheetOpen = false },
        )
    }
}

// Why: a panel beside the list is closed, not gone back from: the list never left.
@Composable
private fun EpisodeSeriesNavigationIcon(
    isInSidePanel: Boolean,
    onEvent: (EpisodeSeriesUiEvent) -> Unit,
) {
    if (isInSidePanel) {
        IconButton(onClick = { onEvent(EpisodeSeriesUiEvent.OnCloseClick) }) {
            Icon(
                imageVector = Icons.Default.Close,
                contentDescription = stringResource(R.string.episodes_close),
            )
        }
    } else {
        IconButton(onClick = { onEvent(EpisodeSeriesUiEvent.OnBackClick) }) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = stringResource(R.string.episodes_back),
            )
        }
    }
}

@Composable
private fun EpisodeSeriesList(
    state: EpisodeSeriesUiState.Loaded,
    isInSidePanel: Boolean,
    onEvent: (EpisodeSeriesUiEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    BoxWithConstraints(modifier = modifier) {
        // Why: a panel holds one readable column, however wide the window leaves it.
        val maxContentWidth = if (isInSidePanel) sidePanelContentMaxWidth else contentMaxWidth
        val centeringPadding = ((maxWidth - maxWidth.coerceAtMost(maxContentWidth)) / 2).coerceAtLeast(0.dp)
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = listSidePadding + centeringPadding,
                top = 8.dp,
                end = listSidePadding + centeringPadding,
                bottom = 32.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(segmentedListGap),
        ) {
            item(key = "header") {
                EpisodeSeriesHeader(
                    state = state,
                    onContinueClick = { onEvent(EpisodeSeriesUiEvent.OnContinueClick) },
                )
            }
            seriesParts(
                state = state,
                onEvent = onEvent,
            )
        }
    }
}

private fun LazyListScope.seriesParts(
    state: EpisodeSeriesUiState.Loaded,
    onEvent: (EpisodeSeriesUiEvent) -> Unit,
) {
    state.parts.forEachIndexed { partIndex, part ->
        item(key = "part-$partIndex") {
            EpisodesSectionTitle(
                text = part.title.toText(),
                modifier = Modifier.padding(
                    top = sectionTopSpacing,
                    bottom = sectionTitleSpacing,
                ),
            )
        }
        itemsIndexed(
            items = part.rows,
            key = { _, row -> "episode-${row.number}" },
        ) { index, row ->
            EpisodeRow(
                row = row,
                shape = createSegmentedListItemShape(
                    index = index,
                    count = part.rows.size,
                ),
                onClick = { onEvent(EpisodeSeriesUiEvent.OnEpisodeClick(row.number)) },
                onDownloadClick = { onEvent(EpisodeSeriesUiEvent.OnDownloadClick(row.number)) },
                onCancelDownloadClick = { onEvent(EpisodeSeriesUiEvent.OnCancelDownloadClick(row.number)) },
                onDeleteDownloadClick = { onEvent(EpisodeSeriesUiEvent.OnDeleteDownloadClick(row.number)) },
                onListenedToggle = { isListened ->
                    onEvent(
                        EpisodeSeriesUiEvent.OnListenedToggle(
                            episodeNumber = row.number,
                            isListened = isListened,
                        ),
                    )
                },
            )
        }
    }
}

@Composable
private fun EpisodePartTitleModel.toText(): String = when (this) {
    EpisodePartTitleModel.Introduction -> stringResource(R.string.episodes_part_introduction)

    is EpisodePartTitleModel.Named -> title

    is EpisodePartTitleModel.Range -> stringResource(
        R.string.episodes_part_range,
        firstEpisode,
        lastEpisode,
    )
}
