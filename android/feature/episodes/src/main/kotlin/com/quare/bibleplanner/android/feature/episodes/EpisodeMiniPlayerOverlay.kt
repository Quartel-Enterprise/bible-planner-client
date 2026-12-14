package com.quare.bibleplanner.android.feature.episodes

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import com.quare.bibleplanner.android.designsystem.miniplayer.RootMiniPlayerOverlay
import com.quare.bibleplanner.feature.episodes.presentation.viewmodel.EpisodeMiniPlayerViewModel
import org.koin.compose.viewmodel.koinViewModel

// Why: an episode goes on once its player closes, so it stays a tap away over every screen of the root.
@Composable
fun EpisodeMiniPlayerOverlay(modifier: Modifier = Modifier) {
    val viewModel = koinViewModel<EpisodeMiniPlayerViewModel>()
    val uiState by viewModel.uiState.collectAsState()
    RootMiniPlayerOverlay(
        player = uiState.player,
        modifier = modifier,
    ) { player, cardModifier ->
        EpisodeMiniPlayerCard(
            player = player,
            onEvent = viewModel::onEvent,
            modifier = cardModifier,
        )
    }
}
