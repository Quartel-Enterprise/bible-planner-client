package com.quare.bibleplanner.android.feature.episodes

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.quare.bibleplanner.feature.episodes.presentation.model.ContinueEpisodeKind
import com.quare.bibleplanner.android.designsystem.R as DesignSystemR

@Composable
internal fun continueLabel(
    kind: ContinueEpisodeKind,
    episodeNumber: Int,
): String = when (kind) {
    ContinueEpisodeKind.CONTINUE -> stringResource(
        DesignSystemR.string.episode_continue,
        episodeNumber,
    )

    ContinueEpisodeKind.START -> stringResource(
        DesignSystemR.string.episode_start,
        episodeNumber,
    )

    ContinueEpisodeKind.LISTEN_AGAIN -> stringResource(DesignSystemR.string.episode_listen_again)
}
