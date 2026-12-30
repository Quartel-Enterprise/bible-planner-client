package com.quare.bibleplanner.android.designsystem.episode

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.quare.bibleplanner.android.designsystem.R
import com.quare.bibleplanner.core.presentation.snackbar.AppSnackbarMessage

private const val INTRODUCTION_NUMBER = 0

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
fun episodeContinueLabel(episodeNumber: Int): String = if (isIntroduction(episodeNumber)) {
    stringResource(R.string.episode_continue_introduction)
} else {
    stringResource(
        R.string.episode_continue,
        episodeNumber,
    )
}

@Composable
fun episodeStartLabel(episodeNumber: Int): String = if (isIntroduction(episodeNumber)) {
    stringResource(R.string.episode_start_introduction)
} else {
    stringResource(
        R.string.episode_start,
        episodeNumber,
    )
}

// Why: a series counts from its introduction, which people know by its name rather than by a number.
fun isIntroduction(episodeNumber: Int): Boolean = episodeNumber == INTRODUCTION_NUMBER

fun Context.createEpisodePlaybackFailureMessage(): AppSnackbarMessage = AppSnackbarMessage.Text(
    text = getString(R.string.episode_playback_failed),
    isDismissible = true,
)
