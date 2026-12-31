package com.quare.bibleplanner.android.feature.testertools

import androidx.annotation.StringRes
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavKey
import com.quare.bibleplanner.android.designsystem.action.ActionCollector
import com.quare.bibleplanner.android.designsystem.theme.ExpressiveTheme
import com.quare.bibleplanner.android.navigation.getProfileDetailPane
import com.quare.bibleplanner.core.model.route.TesterToolsNavRoute
import com.quare.bibleplanner.core.model.route.getLandscapeDialogPane
import com.quare.bibleplanner.core.model.route.getSheetPane
import com.quare.bibleplanner.feature.testertools.presentation.model.TesterToolsMessage
import com.quare.bibleplanner.feature.testertools.presentation.model.TesterToolsUiAction
import com.quare.bibleplanner.feature.testertools.presentation.viewmodel.TesterToolsViewModel
import org.koin.compose.viewmodel.koinViewModel

// Why: like the other pages of the Profile, a sheet over it on a phone and the panel beside it on a wide screen.
internal fun TesterToolsNavRoute.toNavEntry(): NavEntry<NavKey> = NavEntry(
    key = this,
    metadata = getSheetPane() + getLandscapeDialogPane() + getProfileDetailPane(route = this),
) {
    val viewModel = koinViewModel<TesterToolsViewModel>()
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    // Why: the sheet stays open over the root's snackbars, so its messages show inside it.
    val snackbarHostState = remember { SnackbarHostState() }
    ActionCollector(viewModel.uiAction) { uiAction ->
        when (uiAction) {
            is TesterToolsUiAction.ShowMessage -> snackbarHostState.showSnackbar(
                message = context.getString(uiAction.message.toText()),
                withDismissAction = true,
            )
        }
    }
    ExpressiveTheme {
        TesterToolsContent(
            uiState = uiState,
            snackbarHostState = snackbarHostState,
            onEvent = viewModel::onEvent,
        )
    }
}

@StringRes
private fun TesterToolsMessage.toText(): Int = when (this) {
    TesterToolsMessage.QUOTA_RESET -> R.string.tester_tools_message_reset
    TesterToolsMessage.QUOTA_EXHAUSTED -> R.string.tester_tools_message_exhausted
    TesterToolsMessage.ALL_QUOTAS_RESET -> R.string.tester_tools_message_all_reset
    TesterToolsMessage.ACTION_FAILED -> R.string.tester_tools_message_failed
}
