package com.quare.bibleplanner.android.feature.episodes

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.quare.bibleplanner.feature.episodes.presentation.model.ContinueEpisodeKind

@Composable
internal fun continueLabel(
    kind: ContinueEpisodeKind,
    episodeNumber: Int,
): String = when (kind) {
    ContinueEpisodeKind.CONTINUE -> stringResource(
        R.string.episodes_continue_episode,
        episodeNumber,
    )

    ContinueEpisodeKind.START -> stringResource(
        R.string.episodes_start_episode,
        episodeNumber,
    )

    ContinueEpisodeKind.LISTEN_AGAIN -> stringResource(R.string.episodes_listen_again)
}

@Composable
internal fun progressLabel(
    listenedCount: Int,
    episodeCount: Int,
    percent: Int,
): String = stringResource(
    R.string.episodes_progress,
    listenedCount,
    episodeCount,
    percent,
)
