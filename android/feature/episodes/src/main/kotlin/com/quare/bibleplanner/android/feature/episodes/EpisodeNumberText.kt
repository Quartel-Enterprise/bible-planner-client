package com.quare.bibleplanner.android.feature.episodes

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.quare.bibleplanner.core.episodes.domain.model.isIntroduction
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeRowUiModel

@Composable
internal fun episodeNumberLabel(episodeNumber: Int): String = if (isIntroduction(episodeNumber)) {
    stringResource(R.string.episodes_part_introduction)
} else {
    stringResource(
        R.string.episodes_episode_number,
        episodeNumber,
    )
}

@Composable
internal fun fullEpisodeNumberLabel(
    episodeNumber: Int,
    episodeCount: Int?,
): String = when {
    isIntroduction(episodeNumber) -> stringResource(R.string.episodes_part_introduction)

    episodeCount == null -> stringResource(
        R.string.episode_player_episode,
        episodeNumber,
    )

    else -> stringResource(
        R.string.episode_player_episode_of,
        episodeNumber,
        episodeCount,
    )
}

// Why: the row says "Introduction" under the title already, where the others say their chapters.
@Composable
internal fun numberedEpisodeTitle(
    episodeNumber: Int,
    title: String,
): String = if (isIntroduction(episodeNumber)) {
    title
} else {
    stringResource(
        R.string.episode_player_row_title,
        episodeNumber,
        title,
    )
}

@Composable
internal fun episodePassageLabel(
    row: EpisodeRowUiModel,
    bookName: String,
): String = chaptersText(
    bookName = bookName,
    firstChapter = row.firstChapter,
    lastChapter = row.lastChapter,
).takeUnless { isIntroduction(row.number) } ?: stringResource(R.string.episodes_part_introduction)

@Composable
internal fun episodeOfBookLabel(
    bookName: String,
    episodeNumber: Int,
): String = if (isIntroduction(episodeNumber)) {
    stringResource(
        R.string.episodes_book_introduction,
        bookName,
    )
} else {
    stringResource(
        R.string.episodes_search_episode_label,
        bookName,
        episodeNumber,
    )
}

@Composable
internal fun episodeRemovalLabel(
    bookName: String,
    episodeNumber: Int,
): String = if (isIntroduction(episodeNumber)) {
    stringResource(
        R.string.episodes_downloads_remove_introduction,
        bookName,
    )
} else {
    stringResource(
        R.string.episodes_downloads_remove_item,
        bookName,
        episodeNumber,
    )
}

@Composable
internal fun episodeRemovalMessage(episodeNumber: Int): String = if (isIntroduction(episodeNumber)) {
    stringResource(R.string.episodes_download_remove_introduction_message)
} else {
    stringResource(
        R.string.episodes_download_remove_message,
        episodeNumber,
    )
}
