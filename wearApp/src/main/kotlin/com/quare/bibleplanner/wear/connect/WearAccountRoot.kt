package com.quare.bibleplanner.wear.connect

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.wear.compose.material3.SwipeToDismissBox
import com.quare.bibleplanner.core.watch.domain.model.WatchScreen
import com.quare.bibleplanner.core.watch.domain.usecase.TrackWatchScreen
import com.quare.bibleplanner.core.watch.presentation.connect.WatchConnectUiEvent
import com.quare.bibleplanner.core.watch.presentation.connect.WatchConnectUiState
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel

// Why: a swipe on these leaves the app, and on the others it goes back to the start of the flow.
private val WatchConnectUiState.isFirstScreen: Boolean
    get() = this == WatchConnectUiState.Loading ||
        this is WatchConnectUiState.Welcome ||
        this is WatchConnectUiState.SessionEnded ||
        this == WatchConnectUiState.DownloadingPlan

// Why: every screen of the watch belongs to an account, so without one the app is the connect flow and nothing else.
@Composable
internal fun WearAccountRoot(signedInContent: @Composable () -> Unit) {
    val presenter = koinViewModel<WearConnectViewModel>().presenter
    val uiState by presenter.uiState.collectAsStateWithLifecycle()
    if (uiState == WatchConnectUiState.SignedIn) {
        signedInContent()
    } else {
        ConnectRoot(
            uiState = uiState,
            onEvent = presenter::onEvent,
        )
    }
}

@Composable
private fun ConnectRoot(
    uiState: WatchConnectUiState,
    onEvent: (WatchConnectUiEvent) -> Unit,
) {
    val trackWatchScreen = koinInject<TrackWatchScreen>()
    val isLoading = uiState == WatchConnectUiState.Loading
    LaunchedEffect(isLoading) { if (!isLoading) trackWatchScreen(WatchScreen.CONNECT) }
    if (uiState.isFirstScreen) {
        WearConnectScreen(
            uiState = uiState,
            onEvent = onEvent,
        )
    } else {
        SwipeToDismissBox(onDismissed = { onEvent(WatchConnectUiEvent.OnBack) }) { isBackground ->
            if (isBackground) {
                Box(modifier = Modifier.fillMaxSize())
            } else {
                WearConnectScreen(
                    uiState = uiState,
                    onEvent = onEvent,
                )
            }
        }
    }
}
