package com.quare.bibleplanner.wear.episodes

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Lock
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.wear.compose.foundation.lazy.TransformingLazyColumn
import androidx.wear.compose.foundation.lazy.TransformingLazyColumnScope
import androidx.wear.compose.foundation.lazy.items
import androidx.wear.compose.foundation.lazy.rememberTransformingLazyColumnState
import androidx.wear.compose.material3.ButtonDefaults
import androidx.wear.compose.material3.FilledTonalButton
import androidx.wear.compose.material3.Icon
import androidx.wear.compose.material3.ListHeader
import androidx.wear.compose.material3.ListHeaderDefaults
import androidx.wear.compose.material3.ScreenScaffold
import androidx.wear.compose.material3.SurfaceTransformation
import androidx.wear.compose.material3.Text
import androidx.wear.compose.material3.lazy.TransformationSpec
import androidx.wear.compose.material3.lazy.rememberTransformationSpec
import androidx.wear.compose.material3.lazy.transformedHeight
import com.quare.bibleplanner.core.books.util.getBookName
import com.quare.bibleplanner.core.watch.presentation.episodelist.WatchEpisodeListUiEvent
import com.quare.bibleplanner.core.watch.presentation.episodelist.WatchEpisodeListUiState
import com.quare.bibleplanner.core.watch.presentation.episodelist.WatchEpisodeRowStatus
import com.quare.bibleplanner.core.watch.presentation.episodelist.WatchEpisodeSeriesModel
import com.quare.bibleplanner.wear.R
import com.quare.bibleplanner.wear.component.LoadingScreen
import com.quare.bibleplanner.wear.component.SecondaryText
import com.quare.bibleplanner.wear.component.isAmbient
import com.quare.bibleplanner.wear.component.withoutTop

@Composable
internal fun WearEpisodeListScreen(
    uiState: WatchEpisodeListUiState,
    onEvent: (WatchEpisodeListUiEvent) -> Unit,
) {
    when (uiState) {
        WatchEpisodeListUiState.Loading -> LoadingScreen()

        is WatchEpisodeListUiState.Loaded -> SeriesScreen(
            series = uiState.series,
            onEvent = onEvent,
        )

        is WatchEpisodeListUiState.Unavailable -> EpisodesUnavailableScreen(
            reason = uiState.reason,
            noConnectionMessage = stringResource(R.string.wear_episodes_no_connection_message),
            unavailableTitle = stringResource(R.string.wear_episodes_unavailable_title),
            isCrownScrollEnabled = true,
            topItem = null,
            onRetryClick = { onEvent(WatchEpisodeListUiEvent.OnRetryClick) },
        )
    }
}

@Composable
private fun SeriesScreen(
    series: List<WatchEpisodeSeriesModel>,
    onEvent: (WatchEpisodeListUiEvent) -> Unit,
) {
    val columnState = rememberTransformingLazyColumnState()
    val transformationSpec = rememberTransformationSpec()
    val isTopEdgeToEdge = series.firstOrNull()?.coverUrl != null
    val isAmbient = isAmbient()
    ScreenScaffold(scrollState = columnState) { contentPadding ->
        TransformingLazyColumn(
            state = columnState,
            contentPadding = if (isTopEdgeToEdge) contentPadding.withoutTop() else contentPadding,
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            series.forEachIndexed { index, bookSeries ->
                seriesItems(
                    series = bookSeries,
                    topPadding = if (index == 0) contentPadding.calculateTopPadding() else null,
                    isAmbient = isAmbient,
                    transformationSpec = transformationSpec,
                    onEvent = onEvent,
                )
            }
        }
    }
}

private fun TransformingLazyColumnScope.seriesItems(
    series: WatchEpisodeSeriesModel,
    topPadding: Dp?,
    isAmbient: Boolean,
    transformationSpec: TransformationSpec,
    onEvent: (WatchEpisodeListUiEvent) -> Unit,
) {
    if (series.coverUrl == null) {
        headerItems(
            series = series,
            transformationSpec = transformationSpec,
        )
    } else {
        item {
            SeriesCoverHeader(
                series = series,
                topPadding = topPadding,
                isAmbient = isAmbient,
            )
        }
    }
    items(
        items = series.rows,
        key = { row -> "${series.bookId}-${row.number}" },
    ) { row ->
        FilledTonalButton(
            onClick = {
                onEvent(
                    WatchEpisodeListUiEvent.OnEpisodeClick(
                        bookId = series.bookId,
                        row = row,
                    ),
                )
            },
            modifier = Modifier
                .fillMaxWidth()
                .transformedHeight(this, transformationSpec)
                .minimumVerticalContentPadding(ButtonDefaults.minimumVerticalListContentPadding),
            transformation = SurfaceTransformation(transformationSpec),
            secondaryLabel = {
                Text(text = stringResource(R.string.wear_episode_row_details, row.number, row.minutes))
            },
            icon = row.status.toIconOrNull()?.let { icon ->
                {
                    Icon(
                        imageVector = icon,
                        contentDescription = row.status.toDescriptionResOrNull()?.let { res -> stringResource(res) },
                    )
                }
            },
        ) {
            Text(text = row.title)
        }
    }
}

private fun TransformingLazyColumnScope.headerItems(
    series: WatchEpisodeSeriesModel,
    transformationSpec: TransformationSpec,
) {
    item {
        ListHeader(
            modifier = Modifier
                .fillMaxWidth()
                .transformedHeight(this, transformationSpec)
                .minimumVerticalContentPadding(ListHeaderDefaults.minimumTopListContentPadding),
            transformation = SurfaceTransformation(transformationSpec),
        ) {
            Text(text = series.bookId.getBookName())
        }
    }
    item {
        SecondaryText(text = series.getCompletedLabel())
    }
}

@Composable
internal fun WatchEpisodeSeriesModel.getCompletedLabel(): String = pluralStringResource(
    R.plurals.wear_episodes_completed,
    completedCount,
    completedCount,
    episodeCount,
)

private fun WatchEpisodeRowStatus.toIconOrNull(): ImageVector? = when (this) {
    WatchEpisodeRowStatus.TO_LISTEN -> null
    WatchEpisodeRowStatus.PLAYING -> Icons.Default.GraphicEq
    WatchEpisodeRowStatus.LOCKED -> Icons.Default.Lock
    WatchEpisodeRowStatus.COMPLETED -> Icons.Default.CheckCircle
}

private fun WatchEpisodeRowStatus.toDescriptionResOrNull(): Int? = when (this) {
    WatchEpisodeRowStatus.TO_LISTEN -> null
    WatchEpisodeRowStatus.PLAYING -> R.string.wear_episode_playing
    WatchEpisodeRowStatus.LOCKED -> R.string.wear_episode_locked
    WatchEpisodeRowStatus.COMPLETED -> R.string.wear_episode_completed
}
