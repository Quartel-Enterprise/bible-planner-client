package com.quare.bibleplanner.android.feature.listeningplayer

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.quare.bibleplanner.android.designsystem.theme.ExpressiveTheme
import com.quare.bibleplanner.android.navigation.ReaderListenPane
import com.quare.bibleplanner.feature.read.presentation.listening.player.ChapterListeningPlayerViewModel
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

internal class ListeningPlayerPane : ReaderListenPane {
    @Composable
    override fun Content(onListenClick: () -> Unit) {
        // Why: the embedded player never navigates, and its own key keeps it apart from a player sheet's ViewModel.
        val viewModel = koinViewModel<ChapterListeningPlayerViewModel>(key = EMBEDDED_PLAYER_KEY) {
            parametersOf(true)
        }
        val uiState by viewModel.uiState.collectAsState()
        ExpressiveTheme {
            ListeningPlayerPaneContent(
                uiState = uiState,
                onEvent = viewModel::onEvent,
                onListenClick = onListenClick,
            )
        }
    }

    private companion object {
        const val EMBEDDED_PLAYER_KEY = "embedded_listening_player"
    }
}
