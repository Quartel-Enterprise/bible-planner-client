package com.quare.bibleplanner.android.feature.read

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import com.quare.bibleplanner.android.designsystem.action.ActionCollector
import com.quare.bibleplanner.android.designsystem.miniplayer.RootMiniPlayerOverlay
import com.quare.bibleplanner.core.presentation.snackbar.AppSnackbarController
import com.quare.bibleplanner.core.presentation.snackbar.AppSnackbarMessage
import com.quare.bibleplanner.feature.read.presentation.listening.miniplayer.ListeningMiniPlayerUiAction
import com.quare.bibleplanner.feature.read.presentation.listening.miniplayer.ListeningMiniPlayerViewModel
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel

/*
 * Why: listening goes on once the reader closes, so the chapter playing stays a tap away over every screen of the
 * root. While a reader, which draws its own with its bottom bar, shows, the ViewModel hides this one.
 */
@Composable
fun ListeningMiniPlayerOverlay(modifier: Modifier = Modifier) {
    val viewModel = koinViewModel<ListeningMiniPlayerViewModel>()
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    val appSnackbarController = koinInject<AppSnackbarController>()
    ActionCollector(viewModel.uiAction) { uiAction ->
        when (uiAction) {
            ListeningMiniPlayerUiAction.ShowSleepTimerEnded -> appSnackbarController.show(
                AppSnackbarMessage.Text(
                    text = context.getString(R.string.read_listening_sleep_timer_ended),
                    isDismissible = true,
                ),
            )
        }
    }
    RootMiniPlayerOverlay(
        player = uiState.player,
        modifier = modifier,
    ) { player, cardModifier ->
        ListeningMiniPlayerCard(
            player = player,
            onEvent = viewModel::onEvent,
            modifier = cardModifier,
        )
    }
}
