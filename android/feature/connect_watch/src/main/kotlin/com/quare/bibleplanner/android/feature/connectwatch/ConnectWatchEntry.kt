package com.quare.bibleplanner.android.feature.connectwatch

import android.content.Context
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavKey
import com.quare.bibleplanner.android.designsystem.action.ActionCollector
import com.quare.bibleplanner.android.designsystem.theme.ExpressiveTheme
import com.quare.bibleplanner.android.navigation.getProfileDetailPane
import com.quare.bibleplanner.core.model.route.ConnectWatchNavRoute
import com.quare.bibleplanner.core.model.route.getLandscapeDialogPane
import com.quare.bibleplanner.core.model.route.getSheetPane
import com.quare.bibleplanner.core.presentation.snackbar.AppSnackbarController
import com.quare.bibleplanner.core.presentation.snackbar.AppSnackbarMessage
import com.quare.bibleplanner.feature.connectwatch.presentation.model.ConnectWatchUiAction
import com.quare.bibleplanner.feature.connectwatch.presentation.viewmodel.ConnectWatchViewModel
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel

internal fun ConnectWatchNavRoute.toNavEntry(): NavEntry<NavKey> = NavEntry(
    key = this,
    metadata = getSheetPane() + getLandscapeDialogPane() + getProfileDetailPane(route = this),
) {
    val viewModel = koinViewModel<ConnectWatchViewModel>()
    val uiState by viewModel.uiState.collectAsState()
    val appSnackbarController = koinInject<AppSnackbarController>()
    val context = LocalContext.current
    ActionCollector(viewModel.uiAction) { uiAction ->
        when (uiAction) {
            is ConnectWatchUiAction.NotifyConnected ->
                appSnackbarController.show(context.createConnectedMessage(uiAction.deviceName))
        }
    }
    ExpressiveTheme {
        ConnectWatchContent(
            uiState = uiState,
            onEvent = viewModel::onEvent,
        )
    }
}

private fun Context.createConnectedMessage(deviceName: String): AppSnackbarMessage = AppSnackbarMessage.Text(
    text = getString(R.string.connect_watch_connected, deviceName),
    isDismissible = false,
)
