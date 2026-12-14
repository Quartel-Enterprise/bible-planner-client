package com.quare.bibleplanner.android.feature.episodes

import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavKey
import com.quare.bibleplanner.android.designsystem.action.ActionCollector
import com.quare.bibleplanner.android.designsystem.episode.createEpisodePlaybackFailureMessage
import com.quare.bibleplanner.android.designsystem.layout.LocalIsInSidePanel
import com.quare.bibleplanner.android.designsystem.theme.ExpressiveTheme
import com.quare.bibleplanner.android.navigation.getListDetailPane
import com.quare.bibleplanner.core.model.route.EpisodeSeriesNavRoute
import com.quare.bibleplanner.core.model.route.MainNavRouteDestination
import com.quare.bibleplanner.core.presentation.snackbar.AppSnackbarController
import com.quare.bibleplanner.core.presentation.snackbar.AppSnackbarMessage
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeSeriesUiAction
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeSeriesUiEvent
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeSeriesUiState
import com.quare.bibleplanner.feature.episodes.presentation.viewmodel.EpisodeSeriesViewModel
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

internal fun EpisodeSeriesNavRoute.toNavEntry(): NavEntry<NavKey> = NavEntry(
    key = this,
    // Why: on a wide window a series picked on the Episodes tab opens in a panel beside it, as a book does on Books.
    metadata = getListDetailPane(
        itemId = bookId,
        route = this,
        ownerTab = MainNavRouteDestination.Episodes,
    ),
) {
    val viewModel = koinViewModel<EpisodeSeriesViewModel> { parametersOf(this) }
    val uiState by viewModel.uiState.collectAsState()
    val appSnackbarController = koinInject<AppSnackbarController>()
    val context = LocalContext.current
    var celebration by rememberSaveable { mutableStateOf<Pair<String, Int>?>(null) }
    ActionCollector(viewModel.uiAction) { action ->
        when (action) {
            EpisodeSeriesUiAction.ShowPlaybackFailure -> appSnackbarController.show(
                context.createEpisodePlaybackFailureMessage(),
            )

            is EpisodeSeriesUiAction.ShowDownloadFailure -> {
                val messageRes = if (action.isNoStorage) {
                    R.string.episodes_download_no_storage
                } else {
                    R.string.episodes_download_failed
                }
                appSnackbarController.show(
                    AppSnackbarMessage.Text(
                        text = context.getString(messageRes),
                        isDismissible = true,
                    ),
                )
            }
        }
    }
    ExpressiveTheme {
        EpisodeSeriesContent(
            state = uiState,
            isInSidePanel = LocalIsInSidePanel.current,
            onEvent = viewModel::onEvent,
        )
        val loaded = uiState as? EpisodeSeriesUiState.Loaded
        val pendingCelebration = loaded?.pendingCelebrationEpisodeCount
        // Why: the celebration is saved once it shows, so the dialog keeps its own copy of what it shows.
        LaunchedEffect(pendingCelebration) {
            if (pendingCelebration != null && loaded != null) {
                celebration = loaded.bookName to pendingCelebration
                viewModel.onEvent(EpisodeSeriesUiEvent.OnSeriesCompletedShown(pendingCelebration))
            }
        }
        celebration?.let { (bookName, episodeCount) ->
            EpisodeSeriesCompletedDialog(
                bookName = bookName,
                episodeCount = episodeCount,
                onDismiss = { celebration = null },
            )
        }
    }
}
