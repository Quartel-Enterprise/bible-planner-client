package com.quare.bibleplanner.android.feature.legal

import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalUriHandler
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavKey
import com.quare.bibleplanner.android.designsystem.action.ActionCollector
import com.quare.bibleplanner.android.designsystem.theme.ExpressiveTheme
import com.quare.bibleplanner.core.model.route.LegalDocumentNavRoute
import com.quare.bibleplanner.feature.legal.presentation.model.LegalDocumentUiAction
import com.quare.bibleplanner.feature.legal.presentation.viewmodel.LegalDocumentViewModel
import kotlinx.coroutines.flow.filterIsInstance
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

internal fun LegalDocumentNavRoute.toNavEntry(): NavEntry<NavKey> = NavEntry(key = this) {
    val viewModel = koinViewModel<LegalDocumentViewModel> { parametersOf(this) }
    val uiState by viewModel.uiState.collectAsState()
    val uriHandler = LocalUriHandler.current
    ActionCollector(viewModel.uiAction) { action ->
        when (action) {
            // Why: a device with no browser or mail app throws; the link then does nothing.
            is LegalDocumentUiAction.OpenUrl -> runCatching { uriHandler.openUri(action.url) }

            // Why: the list scrolls itself (sectionScrolls).
            is LegalDocumentUiAction.ScrollToSection -> Unit
        }
    }
    val sectionScrolls = remember(viewModel) {
        viewModel.uiAction.filterIsInstance<LegalDocumentUiAction.ScrollToSection>()
    }
    ExpressiveTheme {
        LegalDocumentContent(
            uiState = uiState,
            sectionScrolls = sectionScrolls,
            onEvent = viewModel::onEvent,
        )
    }
}
