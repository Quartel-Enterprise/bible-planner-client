package com.quare.bibleplanner.android.designsystem.episode

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.quare.bibleplanner.android.designsystem.R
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

fun Context.createEpisodePlaybackFailureMessage(): AppSnackbarMessage = AppSnackbarMessage.Text(
    text = getString(R.string.episode_playback_failed),
    isDismissible = true,
)
