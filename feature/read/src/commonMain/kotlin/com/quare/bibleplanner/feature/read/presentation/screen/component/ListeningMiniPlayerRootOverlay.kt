package com.quare.bibleplanner.feature.read.presentation.screen.component

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.quare.bibleplanner.core.model.navigation.AppBackStack
import com.quare.bibleplanner.core.model.route.ReadNavRoute
import com.quare.bibleplanner.feature.read.presentation.listening.miniplayer.ListeningMiniPlayerViewModel
import com.quare.bibleplanner.feature.read.presentation.listening.model.ListeningPlayerUiModel
import com.quare.bibleplanner.ui.utils.bottomPadding
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel

/*
 * Why: listening goes on once the reader closes, so the shared Compose root (the fallback the native roots replaced,
 * and the shared end-to-end flows) keeps the chapter playing in reach over its screens too. The reader on top draws
 * its own.
 */
@Composable
fun ListeningMiniPlayerRootOverlay(
    bottomInsetPx: () -> Float,
    modifier: Modifier = Modifier,
) {
    val viewModel = koinViewModel<ListeningMiniPlayerViewModel>()
    val uiState by viewModel.uiState.collectAsState()
    val backStack by koinInject<AppBackStack>().entries.collectAsState()
    val player = uiState.player
    val lastPlayer = remember { LastRootPlayer() }
    // Why: the session ends before the bar slides out, and an emptied bar would collapse while it leaves.
    val shownPlayer = player?.also { lastPlayer.player = it } ?: lastPlayer.player
    Box(modifier = modifier.fillMaxSize()) {
        AnimatedVisibility(
            visible = player != null && backStack.lastOrNull() !is ReadNavRoute,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .bottomPadding(heightPx = bottomInsetPx),
            enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
            exit = slideOutVertically(targetOffsetY = { it }) + fadeOut(),
        ) {
            shownPlayer?.let { shown ->
                ListeningMiniPlayerBar(
                    player = shown,
                    onEvent = viewModel::onEvent,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

// Why: a plain holder, since the kept player only feeds the exit animation and must not trigger a composition.
private class LastRootPlayer {
    var player: ListeningPlayerUiModel? = null
}
