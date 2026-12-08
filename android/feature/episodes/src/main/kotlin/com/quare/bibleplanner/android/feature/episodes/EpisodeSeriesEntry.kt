package com.quare.bibleplanner.android.feature.episodes

import android.content.Context
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavKey
import com.quare.bibleplanner.android.designsystem.action.ActionCollector
import com.quare.bibleplanner.android.designsystem.layout.LocalIsInSidePanel
import com.quare.bibleplanner.android.designsystem.theme.ExpressiveTheme
import com.quare.bibleplanner.android.navigation.getListDetailPane
import com.quare.bibleplanner.core.model.route.EpisodeSeriesNavRoute
import com.quare.bibleplanner.core.model.route.MainNavRouteDestination
import com.quare.bibleplanner.core.presentation.snackbar.AppSnackbarController
import com.quare.bibleplanner.core.presentation.snackbar.AppSnackbarMessage
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeSeriesUiAction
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
    ActionCollector(viewModel.uiAction) { action ->
        when (action) {
            EpisodeSeriesUiAction.ShowPlaybackFailure -> appSnackbarController.show(context.createFailureMessage())
        }
    }
    ExpressiveTheme {
        EpisodeSeriesContent(
            state = uiState,
            isInSidePanel = LocalIsInSidePanel.current,
            onEvent = viewModel::onEvent,
        )
    }
}

private fun Context.createFailureMessage(): AppSnackbarMessage = AppSnackbarMessage.Text(
    text = getString(R.string.episodes_playback_failed),
    isDismissible = true,
)
