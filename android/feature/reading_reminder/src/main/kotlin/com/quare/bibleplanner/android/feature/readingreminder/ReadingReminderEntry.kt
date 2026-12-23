package com.quare.bibleplanner.android.feature.readingreminder

import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavKey
import com.quare.bibleplanner.android.designsystem.action.ActionCollector
import com.quare.bibleplanner.android.designsystem.action.openNotificationSettings
import com.quare.bibleplanner.android.designsystem.theme.ExpressiveTheme
import com.quare.bibleplanner.android.navigation.getProfileDetailPane
import com.quare.bibleplanner.core.model.route.ReadingReminderNavRoute
import com.quare.bibleplanner.core.model.route.getLandscapeDialogPane
import com.quare.bibleplanner.core.model.route.getSheetPane
import com.quare.bibleplanner.feature.readingreminder.presentation.model.ReadingReminderUiAction
import com.quare.bibleplanner.feature.readingreminder.presentation.model.ReadingReminderUiEvent
import com.quare.bibleplanner.feature.readingreminder.presentation.viewmodel.ReadingReminderViewModel
import org.koin.compose.viewmodel.koinViewModel

internal fun ReadingReminderNavRoute.toNavEntry(): NavEntry<NavKey> = NavEntry(
    key = this,
    metadata = getSheetPane() + getLandscapeDialogPane() + getProfileDetailPane(route = this),
) {
    val viewModel = koinViewModel<ReadingReminderViewModel>()
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.onEvent(ReadingReminderUiEvent.OnResume) }
    ActionCollector(viewModel.uiAction) { action ->
        when (action) {
            ReadingReminderUiAction.OpenNotificationSettings -> context.openNotificationSettings()
        }
    }
    ExpressiveTheme {
        ReadingReminderContent(
            uiState = uiState,
            onEvent = viewModel::onEvent,
        )
    }
}
