package com.quare.bibleplanner.wear.episodes

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.quare.bibleplanner.core.books.util.getBookName
import com.quare.bibleplanner.core.episodes.domain.model.isIntroduction
import com.quare.bibleplanner.core.watch.presentation.episodelist.WatchEpisodeRowModel
import com.quare.bibleplanner.core.watch.presentation.episodeplayer.WatchEpisodePlayerUiState
import com.quare.bibleplanner.core.watch.presentation.episodes.WatchEpisodesUiState
import com.quare.bibleplanner.wear.R

@Composable
internal fun WatchEpisodesUiState.Loaded.getSummaryLabel(): String {
    val bookName = bookId.getBookName()
    return if (isIntroduction(episodeNumber)) {
        stringResource(
            R.string.wear_episode_introduction_summary,
            bookName,
            minutes,
        )
    } else {
        stringResource(
            R.string.wear_episode_summary,
            bookName,
            episodeNumber,
            minutes,
        )
    }
}

@Composable
internal fun WatchEpisodeRowModel.getDetailsLabel(): String = if (isIntroduction(number)) {
    stringResource(
        R.string.wear_episode_introduction_row_details,
        minutes,
    )
} else {
    stringResource(
        R.string.wear_episode_row_details,
        number,
        minutes,
    )
}

// Why: an episode already playing, opened without a connection, doesn't know how many there are.
@Composable
internal fun WatchEpisodePlayerUiState.Player.getPositionLabel(): String {
    val bookName = bookId.getBookName()
    val count = episodeCount
    return when {
        isIntroduction(episodeNumber) -> stringResource(
            R.string.wear_episode_introduction_position,
            bookName,
        )

        count == null -> stringResource(
            R.string.wear_episode_position_only,
            bookName,
            episodeNumber,
        )

        else -> stringResource(
            R.string.wear_episode_position,
            bookName,
            episodeNumber,
            count,
        )
    }
}
