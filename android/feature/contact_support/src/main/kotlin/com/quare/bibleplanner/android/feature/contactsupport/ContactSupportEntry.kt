package com.quare.bibleplanner.android.feature.contactsupport

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavKey
import com.quare.bibleplanner.android.designsystem.action.ActionCollector
import com.quare.bibleplanner.android.designsystem.action.rememberEmailAppLauncher
import com.quare.bibleplanner.android.designsystem.action.showCopied
import com.quare.bibleplanner.android.designsystem.clipboard.toClipEntry
import com.quare.bibleplanner.android.designsystem.theme.ExpressiveTheme
import com.quare.bibleplanner.core.model.route.ContactSupportNavRoute
import com.quare.bibleplanner.core.model.route.getLandscapeDialogPane
import com.quare.bibleplanner.core.model.route.getSheetPane
import com.quare.bibleplanner.feature.contactsupport.presentation.model.ContactSupportUiAction
import com.quare.bibleplanner.feature.contactsupport.presentation.viewmodel.ContactSupportViewModel
import org.koin.compose.viewmodel.koinViewModel

internal fun ContactSupportNavRoute.toNavEntry(): NavEntry<NavKey> = NavEntry(
    key = this,
    metadata = getSheetPane() + getLandscapeDialogPane(),
) {
    val viewModel = koinViewModel<ContactSupportViewModel>()
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    val clipboard = LocalClipboard.current
    val uriHandler = LocalUriHandler.current
    val snackbarHostState = remember { SnackbarHostState() }
    val emailAppLauncher = rememberEmailAppLauncher()
    ActionCollector(viewModel.uiAction) { uiAction ->
        when (uiAction) {
            is ContactSupportUiAction.OpenLink -> {
                /*
                 * Why: with no email app, or a launch the system refused, the tap did nothing at all; the message
                 * points to the address and its copy button.
                 */
                if (!emailAppLauncher.open(uiAction.url)) {
                    snackbarHostState.showSnackbar(context.getString(R.string.contact_support_no_email_app))
                }
            }

            // Why: openUri throws when nothing on the device opens the link, such as a profile with no browser.
            is ContactSupportUiAction.OpenWhatsApp -> runCatching { uriHandler.openUri(uiAction.url) }.onFailure {
                snackbarHostState.showSnackbar(context.getString(R.string.contact_support_whatsapp_not_opened))
            }

            is ContactSupportUiAction.Copy -> clipboard.setClipEntry(uiAction.text.toClipEntry())

            ContactSupportUiAction.NotifyEmailCopied -> snackbarHostState.showCopied(
                message = context.getString(R.string.contact_support_email_copied),
            )
        }
    }
    ExpressiveTheme {
        ContactSupportContent(
            uiState = uiState,
            snackbarHostState = snackbarHostState,
            onEvent = viewModel::onEvent,
        )
    }
}
