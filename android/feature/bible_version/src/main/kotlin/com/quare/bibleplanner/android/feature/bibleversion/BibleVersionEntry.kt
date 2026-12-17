package com.quare.bibleplanner.android.feature.bibleversion

import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavKey
import com.quare.bibleplanner.android.designsystem.layout.LocalWideDialog
import com.quare.bibleplanner.android.designsystem.theme.ExpressiveTheme
import com.quare.bibleplanner.core.model.route.BibleVersionSelectorRoute
import com.quare.bibleplanner.core.model.route.getWideDialogPane
import com.quare.bibleplanner.feature.bibleversion.presentation.BibleVersionViewModel
import com.quare.bibleplanner.feature.bibleversion.presentation.model.BibleVersionUiEvent
import org.koin.compose.viewmodel.koinViewModel

internal fun BibleVersionSelectorRoute.toNavEntry(): NavEntry<NavKey> = NavEntry(
    key = this,
    // Why: a page on phones; on wide windows the root draws an entry with this metadata as a dialog over the screen.
    metadata = getWideDialogPane(),
) {
    val viewModel = koinViewModel<BibleVersionViewModel>()
    val uiState by viewModel.uiState.collectAsState()
    val onEvent = viewModel::onEvent
    val wideDialog = LocalWideDialog.current
    SideEffect {
        wideDialog?.onDismissRequest = { onEvent(BibleVersionUiEvent.OnDismiss) }
    }
    ExpressiveTheme {
        BibleVersionContent(
            uiState = uiState,
            isDialog = wideDialog != null,
            onEvent = onEvent,
        )
    }
}
