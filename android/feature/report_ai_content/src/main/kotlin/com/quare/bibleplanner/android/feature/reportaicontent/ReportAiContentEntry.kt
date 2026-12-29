package com.quare.bibleplanner.android.feature.reportaicontent

import android.os.Build
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavKey
import com.quare.bibleplanner.android.designsystem.action.ActionCollector
import com.quare.bibleplanner.android.designsystem.action.openEmailApp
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
    // Why: a second tap before the email app shows up would open it twice; coming back to the app lifts the guard.
    var isOpeningEmail by remember { mutableStateOf(false) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { isOpeningEmail = false }
    ActionCollector(viewModel.uiAction) { uiAction ->
        when (uiAction) {
            is ReportAiContentUiAction.OpenEmail -> if (!isOpeningEmail) {
                isOpeningEmail = context.openEmailApp(uiAction.mailto)
                if (!isOpeningEmail) {
                    val result = snackbarHostState.showSnackbar(
                        message = context.getString(R.string.report_ai_content_no_email_app, uiAction.address),
                        actionLabel = context.getString(R.string.report_ai_content_copy),
                        duration = SnackbarDuration.Long,
                    )
                    if (result == SnackbarResult.ActionPerformed) {
                        viewModel.onEvent(ReportAiContentUiEvent.OnCopyAddressClick)
                    }
                }
            }

            is ReportAiContentUiAction.CopyAddress -> {
                clipboard.setClipEntry(uiAction.address.toClipEntry())
                // Why: from Android 13 the system confirms every copy itself.
                if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
                    snackbarHostState.showSnackbar(context.getString(R.string.report_ai_content_address_copied))
                }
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
