package com.quare.bibleplanner.android.designsystem.episode

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.quare.bibleplanner.android.designsystem.R
import com.quare.bibleplanner.core.episodes.domain.model.ContinueEpisodeKind
import com.quare.bibleplanner.core.episodes.domain.model.isIntroduction
import com.quare.bibleplanner.core.presentation.snackbar.AppSnackbarMessage

// Why: the Episodes tab, a series and a book's series card word the progress of a series alike.
@Composable
fun episodeProgressLabel(
    listenedCount: Int,
    episodeCount: Int,
    percent: Int,
): String = stringResource(
    R.string.episode_progress,
    listenedCount,
    episodeCount,
    percent,
)

@Composable
fun continueEpisodeLabel(
    kind: ContinueEpisodeKind,
    episodeNumber: Int,
): String = when (kind) {
    ContinueEpisodeKind.CONTINUE -> continueLabel(episodeNumber)
    ContinueEpisodeKind.START -> startLabel(episodeNumber)
    ContinueEpisodeKind.LISTEN_AGAIN -> stringResource(R.string.episode_listen_again)
}

@Composable
private fun continueLabel(episodeNumber: Int): String = if (isIntroduction(episodeNumber)) {
    stringResource(R.string.episode_continue_introduction)
} else {
    stringResource(
        R.string.episode_continue,
        episodeNumber,
    )
}

@Composable
private fun startLabel(episodeNumber: Int): String = if (isIntroduction(episodeNumber)) {
    stringResource(R.string.episode_start_introduction)
} else {
    stringResource(
        R.string.episode_start,
        episodeNumber,
    )
}

fun Context.createEpisodePlaybackFailureMessage(): AppSnackbarMessage = AppSnackbarMessage.Text(
    text = getString(R.string.episode_playback_failed),
    isDismissible = true,
)
