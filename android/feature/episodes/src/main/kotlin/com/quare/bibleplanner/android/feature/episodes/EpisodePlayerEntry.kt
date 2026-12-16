package com.quare.bibleplanner.android.feature.episodes

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.LifecycleStartEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavKey
import com.quare.bibleplanner.android.designsystem.action.ActionCollector
import com.quare.bibleplanner.android.designsystem.theme.ExpressiveTheme
import com.quare.bibleplanner.core.model.route.EpisodePlayerNavRoute
import com.quare.bibleplanner.core.presentation.snackbar.AppSnackbarController
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodePlayerUiAction
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodePlayerUiEvent
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodePlayerUiState
import com.quare.bibleplanner.feature.episodes.presentation.viewmodel.EpisodePlayerViewModel
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

internal fun EpisodePlayerNavRoute.toNavEntry(): NavEntry<NavKey> = NavEntry(
    key = this,
    metadata = EpisodeWatchMinimizeStates.createMetadata(this),
) {
    EpisodePlayerEntryContent(route = this)
}

@Composable
private fun EpisodePlayerEntryContent(route: EpisodePlayerNavRoute) {
    val minimizeState = remember(route) { EpisodeWatchMinimizeStates.get(route) }
    DisposableEffect(route) {
        onDispose { EpisodeWatchMinimizeStates.remove(route) }
    }
    val viewModel = koinViewModel<EpisodePlayerViewModel> { parametersOf(route) }
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val appSnackbarController = koinInject<AppSnackbarController>()
    val context = LocalContext.current
    ActionCollector(viewModel.uiAction) { action ->
        when (action) {
            is EpisodePlayerUiAction.ShowDownloadFailure -> appSnackbarController.showEpisodeDownloadFailure(
                context = context,
                isNoStorage = action.isNoStorage,
            )
        }
    }
    /*
     * Why: an entry is composed while its scene shows, so the root's mini player steps aside until it leaves. It is
     * shown only while the app is in the foreground too, as on iOS, so an episode ending on the lock screen is left to
     * the series screen's celebration.
     */
    LifecycleStartEffect(viewModel) {
        viewModel.onEvent(EpisodePlayerUiEvent.OnShownChange(isShown = true))
        onStopOrDispose { viewModel.onEvent(EpisodePlayerUiEvent.OnShownChange(isShown = false)) }
    }
    BindEpisodeWatchMinimizeEffect(minimizeState)
    val isInPictureInPicture = rememberEpisodePictureInPicture(
        state = uiState,
        getStageBounds = { minimizeState.stageBounds },
        onEvent = viewModel::onEvent,
    )
    ExpressiveTheme {
        CompositionLocalProvider(LocalEpisodeWatchMinimize provides minimizeState) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .keepPageSizeInPictureInPicture(isInPictureInPicture),
            ) {
                EpisodePlayerContent(
                    state = uiState,
                    onEvent = viewModel::onEvent,
                )
            }
        }
        val loaded = uiState as? EpisodePlayerUiState.Loaded
        /*
         * Why: the celebration waits for a settings sheet to close, and the next episode's countdown waits for it. It
         * waits for the small window to expand too, where a dialog would cover the video with no way to close it.
         */
        loaded
            ?.pendingCelebrationEpisodeCount
            ?.takeIf { loaded.openSheet == null && !isInPictureInPicture }
            ?.let { episodeCount ->
                EpisodeSeriesCompletedDialog(
                    bookName = loaded.bookName,
                    episodeCount = episodeCount,
                    onDismiss = { viewModel.onEvent(EpisodePlayerUiEvent.OnSeriesCompletedShown(episodeCount)) },
                )
            }
        /*
         * Why: the system's small window shows the video alone, as the mini player does, over the page, which stays
         * composed under it so expanding the window brings it back as it was (full screen, panels, orientation).
         */
        if (isInPictureInPicture) EpisodePictureInPictureStageBox(state = uiState)
    }
}
