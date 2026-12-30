package com.quare.bibleplanner.android.feature.episodes

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.quare.bibleplanner.android.designsystem.episode.EpisodeTile
import com.quare.bibleplanner.android.designsystem.fold.FoldListColumns
import com.quare.bibleplanner.android.designsystem.list.columnSectionTitleTraversal
import com.quare.bibleplanner.android.designsystem.search.ReferenceNoticeCard
import com.quare.bibleplanner.android.designsystem.search.SearchCorrectionSection
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeSearchEpisodeUiModel
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodesUiEvent
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodesUiState

private val thumbnailWidth = 112.dp
private val sectionTitleSpacing = 8.dp

// Why: what a search adds above the series it keeps: the closest name to a typo, then a reference's notice or episodes.
internal fun LazyListScope.searchResults(
    state: EpisodesUiState.Loaded,
    foldColumns: FoldListColumns?,
    sectionIndex: Int,
    onEvent: (EpisodesUiEvent) -> Unit,
) {
    state.searchCorrection?.let { correction ->
        firstColumnItem(
            key = "search_correction",
            foldColumns = foldColumns,
        ) {
            SearchCorrectionSection(
                correction = correction,
                onSuggestionClick = { suggestion -> onEvent(EpisodesUiEvent.OnSearchSuggestionClick(suggestion)) },
            )
        }
    }
    state.searchNotice?.let { notice ->
        firstColumnItem(
            key = "search_notice",
            foldColumns = foldColumns,
        ) {
            ReferenceNoticeCard(notice = notice)
        }
    }
    if (state.searchEpisodes.isEmpty()) return
    item(key = "search_episodes_title") {
        EpisodesSectionTitle(
            text = stringResource(R.string.episodes_search_episodes),
            modifier = Modifier
                .padding(bottom = sectionTitleSpacing)
                .columnSectionTitleTraversal(sectionIndex),
        )
    }
    columnRows(
        rows = state.searchEpisodes,
        foldColumns = foldColumns,
        sectionIndex = sectionIndex,
        key = { episode -> "search-${episode.bookId.name}-${episode.row.number}" },
    ) { episode, shape, modifier ->
        EpisodeSearchRow(
            episode = episode,
            shape = shape,
            modifier = modifier,
            onClick = {
                onEvent(
                    EpisodesUiEvent.OnSearchEpisodeClick(
                        bookId = episode.bookId,
                        episodeNumber = episode.row.number,
                    ),
                )
            },
        )
    }
}

@Composable
private fun EpisodeSearchRow(
    episode: EpisodeSearchEpisodeUiModel,
    shape: Shape,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val row = episode.row
    val stateText = row.toStateText()
    Surface(
        onClick = onClick,
        modifier = modifier
            .fillMaxWidth()
            .semantics { if (stateText.isNotEmpty()) stateDescription = stateText },
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    start = 12.dp,
                    top = 10.dp,
                    end = 8.dp,
                    bottom = 10.dp,
                ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            EpisodeTile(
                episodeNumber = row.number,
                progressPercent = row.progressPercent,
                isFinished = row.isFinished,
                isLocked = row.isLocked,
                imageUrl = row.thumbnailUrl,
                modifier = Modifier.width(thumbnailWidth),
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = stringResource(
                        R.string.episodes_search_episode_label,
                        episode.bookName,
                        row.number,
                    ),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = row.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = row.toMetaText(),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            EpisodeRowTrailingIcon(row)
        }
    }
}
