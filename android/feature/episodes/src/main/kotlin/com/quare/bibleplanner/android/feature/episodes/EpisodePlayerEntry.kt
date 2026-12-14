package com.quare.bibleplanner.android.feature.episodes

import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.LifecycleStartEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavKey
import com.quare.bibleplanner.android.designsystem.theme.ExpressiveTheme
import com.quare.bibleplanner.core.model.route.EpisodePlayerNavRoute
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodePlayerUiEvent
import com.quare.bibleplanner.feature.episodes.presentation.viewmodel.EpisodePlayerViewModel
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

internal fun EpisodePlayerNavRoute.toNavEntry(): NavEntry<NavKey> = NavEntry(key = this) {
    val viewModel = koinViewModel<EpisodePlayerViewModel> { parametersOf(this) }
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    // Why: an entry is composed while its scene shows, so the root's mini player steps aside until it leaves.
    DisposableEffect(viewModel) {
        viewModel.onEvent(EpisodePlayerUiEvent.OnShownChange(isShown = true))
        onDispose { viewModel.onEvent(EpisodePlayerUiEvent.OnShownChange(isShown = false)) }
    }
    // Why: with the screen off the activity stops while the audio plays on, and no frame follows the stage there.
    LifecycleStartEffect(viewModel) {
        viewModel.onEvent(EpisodePlayerUiEvent.OnVisibleChange(isVisible = true))
        onStopOrDispose { viewModel.onEvent(EpisodePlayerUiEvent.OnVisibleChange(isVisible = false)) }
    }
    ExpressiveTheme {
        EpisodePlayerContent(
            state = uiState,
            onEvent = viewModel::onEvent,
        )
    }
}
