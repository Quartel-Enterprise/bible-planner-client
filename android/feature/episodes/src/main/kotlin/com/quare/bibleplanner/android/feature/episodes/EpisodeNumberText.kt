package com.quare.bibleplanner.android.feature.episodes

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.quare.bibleplanner.android.designsystem.episode.isIntroduction

// Why: "Ep. 2", or "Introduction" for episode 0.
@Composable
internal fun episodeNumberLabel(episodeNumber: Int): String = if (isIntroduction(episodeNumber)) {
    stringResource(R.string.episodes_part_introduction)
} else {
    stringResource(
        R.string.episodes_episode_number,
        episodeNumber,
    )
}

// Why: "Episode 1 of 16", or "Episode 1" until the series has loaded its count.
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

// Why: "Genesis · Ep. 2", or "Genesis · Introduction".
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
