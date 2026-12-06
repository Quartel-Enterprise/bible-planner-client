package com.quare.bibleplanner.android.feature.read

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.quare.bibleplanner.android.designsystem.action.ActionCollector
import com.quare.bibleplanner.android.designsystem.layout.LocalRootMiniPlayerState
import com.quare.bibleplanner.android.designsystem.layout.bottomPadding
import com.quare.bibleplanner.android.designsystem.layout.rememberNavigationBarBottomPx
import com.quare.bibleplanner.android.designsystem.theme.ExpressiveTheme
import com.quare.bibleplanner.core.presentation.snackbar.AppSnackbarController
import com.quare.bibleplanner.core.presentation.snackbar.AppSnackbarMessage
import com.quare.bibleplanner.feature.read.presentation.listening.miniplayer.ListeningMiniPlayerUiAction
import com.quare.bibleplanner.feature.read.presentation.listening.miniplayer.ListeningMiniPlayerViewModel
import com.quare.bibleplanner.feature.read.presentation.listening.model.ListeningPlayerUiModel
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel

/*
 * Why: listening goes on once the reader closes, so the chapter playing stays a tap away over every screen of the
 * root: above the tab bar on the main screen, and under any other screen, which is laid out above it. The reader
 * draws its own, laid out with its bottom bar, so this one steps aside while a reader shows. It reports its height to
 * RootMiniPlayerState, so what else sits at the bottom (the tabs' lists and FABs, the snackbar, the study card, the
 * screens on top) stays above it.
 */
@Composable
fun ListeningMiniPlayerOverlay(modifier: Modifier = Modifier) {
    val viewModel = koinViewModel<ListeningMiniPlayerViewModel>()
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    val appSnackbarController = koinInject<AppSnackbarController>()
    ActionCollector(viewModel.uiAction) { uiAction ->
        when (uiAction) {
            // Why: a reader on screen tells it itself.
            ListeningMiniPlayerUiAction.ShowSleepTimerEnded -> if (!ShownReaders.isAnyShown) {
                appSnackbarController.show(
                    AppSnackbarMessage.Text(
                        text = context.getString(R.string.read_listening_sleep_timer_ended),
                        isDismissible = true,
                    ),
                )
            }
        }
    }
    val miniPlayerState = LocalRootMiniPlayerState.current
    val navigationBarBottomPx = rememberNavigationBarBottomPx()
    val player = uiState.player
    val lastPlayer = remember { LastShownPlayer() }
    // Why: the session ends before the card slides out, and an emptied card would collapse while it leaves.
    val shownPlayer = player?.also { lastPlayer.player = it } ?: lastPlayer.player
    val isVisible = player != null && !ShownReaders.isAnyShown
    var measuredHeightPx by remember { mutableIntStateOf(0) }
    // Why: read here, so a new measure recomposes; what it covers drops back as soon as it starts to leave.
    val shownHeightPx = if (isVisible) measuredHeightPx.toFloat() else 0f
    SideEffect {
        miniPlayerState.heightPx = shownHeightPx
    }
    DisposableEffect(miniPlayerState) {
        onDispose { miniPlayerState.heightPx = 0f }
    }
    ExpressiveTheme {
        Box(modifier = modifier.fillMaxSize()) {
            AnimatedVisibility(
                visible = isVisible,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .bottomPadding(heightPx = { miniPlayerState.getBaseInsetPx(navigationBarBottomPx()) }),
                enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
                exit = slideOutVertically(targetOffsetY = { it }) + fadeOut(),
            ) {
                shownPlayer?.let { shown ->
                    ListeningMiniPlayerCard(
                        player = shown,
                        onEvent = viewModel::onEvent,
                        modifier = Modifier
                            .onSizeChanged { size -> measuredHeightPx = size.height }
                            .padding(bottom = 4.dp),
                    )
                }
            }
        }
    }
}

// Why: a plain holder, since the kept player only feeds the exit animation and must not trigger a composition.
private class LastShownPlayer {
    var player: ListeningPlayerUiModel? = null
}
