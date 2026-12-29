package com.quare.bibleplanner.android.feature.reportaicontent

import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.LocalContext
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavKey
import com.quare.bibleplanner.android.designsystem.action.ActionCollector
import com.quare.bibleplanner.android.designsystem.action.rememberEmailAppLauncher
import com.quare.bibleplanner.android.designsystem.action.showCopied
import com.quare.bibleplanner.android.designsystem.clipboard.toClipEntry
import com.quare.bibleplanner.android.designsystem.theme.ExpressiveTheme
import com.quare.bibleplanner.core.model.route.ReportAiContentNavRoute
import com.quare.bibleplanner.core.model.route.getLandscapeDialogPane
import com.quare.bibleplanner.core.model.route.getSheetPane
import com.quare.bibleplanner.feature.reportaicontent.presentation.model.ReportAiContentUiAction
import com.quare.bibleplanner.feature.reportaicontent.presentation.model.ReportAiContentUiEvent
import com.quare.bibleplanner.feature.reportaicontent.presentation.viewmodel.ReportAiContentViewModel
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

internal fun ReportAiContentNavRoute.toNavEntry(): NavEntry<NavKey> = NavEntry(
    key = this,
    metadata = getSheetPane() + getLandscapeDialogPane(),
) {
    val viewModel = koinViewModel<ReportAiContentViewModel> { parametersOf(this) }
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    val clipboard = LocalClipboard.current
    val snackbarHostState = remember { SnackbarHostState() }
    val emailAppLauncher = rememberEmailAppLauncher()
    ActionCollector(viewModel.uiAction) { uiAction ->
        when (uiAction) {
            is ReportAiContentUiAction.OpenEmail -> if (!emailAppLauncher.open(uiAction.mailto)) {
                val result = snackbarHostState.showSnackbar(
                    message = context.getString(R.string.report_ai_content_no_email_app, uiAction.address),
                    actionLabel = context.getString(R.string.report_ai_content_copy),
                    duration = SnackbarDuration.Long,
                )
                if (result == SnackbarResult.ActionPerformed) {
                    viewModel.onEvent(ReportAiContentUiEvent.OnCopyAddressClick)
                }
            }

            is ReportAiContentUiAction.CopyAddress -> {
                clipboard.setClipEntry(uiAction.address.toClipEntry())
                snackbarHostState.showCopied(context.getString(R.string.report_ai_content_address_copied))
            }
        }
    }
    ExpressiveTheme {
        ReportAiContentContent(
            uiState = uiState,
            snackbarHostState = snackbarHostState,
            onEvent = viewModel::onEvent,
        )
    }
}
