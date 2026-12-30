package com.quare.bibleplanner.android.feature.episodes

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.quare.bibleplanner.android.designsystem.episode.episodeContinueLabel
import com.quare.bibleplanner.android.designsystem.episode.episodeStartLabel
import com.quare.bibleplanner.core.episodes.domain.model.ContinueEpisodeKind
import com.quare.bibleplanner.android.designsystem.R as DesignSystemR

@Composable
internal fun continueLabel(
    kind: ContinueEpisodeKind,
    episodeNumber: Int,
): String = when (kind) {
    ContinueEpisodeKind.CONTINUE -> episodeContinueLabel(episodeNumber)
    ContinueEpisodeKind.START -> episodeStartLabel(episodeNumber)
    ContinueEpisodeKind.LISTEN_AGAIN -> stringResource(DesignSystemR.string.episode_listen_again)
}
