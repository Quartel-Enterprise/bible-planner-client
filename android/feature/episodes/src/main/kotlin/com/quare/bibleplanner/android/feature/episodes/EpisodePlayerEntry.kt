package com.quare.bibleplanner.android.feature.episodes

import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.LifecycleStartEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavKey
import com.quare.bibleplanner.android.designsystem.theme.ExpressiveTheme
import com.quare.bibleplanner.core.model.route.EpisodePlayerNavRoute
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodePlayerUiEvent
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodePlayerUiState
import com.quare.bibleplanner.feature.episodes.presentation.viewmodel.EpisodePlayerViewModel
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

internal fun EpisodePlayerNavRoute.toNavEntry(): NavEntry<NavKey> = NavEntry(key = this) {
    val viewModel = koinViewModel<EpisodePlayerViewModel> { parametersOf(this) }
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    /*
     * Why: an entry is composed while its scene shows, so the root's mini player steps aside until it leaves. It is
     * shown only while the app is in the foreground too, as on iOS, so an episode ending on the lock screen is left to
     * the series screen's celebration.
     */
    LifecycleStartEffect(viewModel) {
        viewModel.onEvent(EpisodePlayerUiEvent.OnShownChange(isShown = true))
        onStopOrDispose { viewModel.onEvent(EpisodePlayerUiEvent.OnShownChange(isShown = false)) }
    }
    ExpressiveTheme {
        EpisodePlayerContent(
            state = uiState,
            onEvent = viewModel::onEvent,
        )
        val loaded = uiState as? EpisodePlayerUiState.Loaded
        // Why: the celebration waits for a settings sheet to close, and the next episode's countdown waits for it.
        loaded?.pendingCelebrationEpisodeCount?.takeIf { loaded.openSheet == null }?.let { episodeCount ->
            EpisodeSeriesCompletedDialog(
                bookName = loaded.bookName,
                episodeCount = episodeCount,
                onDismiss = { viewModel.onEvent(EpisodePlayerUiEvent.OnSeriesCompletedShown(episodeCount)) },
            )
        }
    }
}
