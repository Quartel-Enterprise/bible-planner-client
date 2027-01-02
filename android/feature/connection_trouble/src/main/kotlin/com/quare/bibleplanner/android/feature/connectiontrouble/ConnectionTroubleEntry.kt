package com.quare.bibleplanner.android.feature.connectiontrouble

import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavKey
import com.quare.bibleplanner.android.designsystem.action.ActionCollector
import com.quare.bibleplanner.android.designsystem.connection.openConnectionFix
import com.quare.bibleplanner.android.designsystem.theme.ExpressiveTheme
import com.quare.bibleplanner.core.model.route.ConnectionTroubleNavRoute
import com.quare.bibleplanner.core.model.route.getLandscapeDialogPane
import com.quare.bibleplanner.core.model.route.getSheetPane
import com.quare.bibleplanner.feature.connectiontrouble.presentation.model.ConnectionTroubleUiAction
import com.quare.bibleplanner.feature.connectiontrouble.presentation.viewmodel.ConnectionTroubleViewModel
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

internal fun ConnectionTroubleNavRoute.toNavEntry(): NavEntry<NavKey> = NavEntry(
    key = this,
    metadata = getSheetPane() + getLandscapeDialogPane(),
) {
    val viewModel = koinViewModel<ConnectionTroubleViewModel> { parametersOf(this) }
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    ActionCollector(viewModel.uiAction) { uiAction ->
        when (uiAction) {
            is ConnectionTroubleUiAction.OpenFix -> context.openConnectionFix(uiAction.cause)
        }
    }
    ExpressiveTheme {
        ConnectionTroubleContent(
            uiState = uiState,
            onEvent = viewModel::onEvent,
        )
    }
}
