package com.quare.bibleplanner.android.feature.applanguage

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import com.quare.bibleplanner.android.designsystem.action.ActionCollector
import com.quare.bibleplanner.feature.applanguage.presentation.model.AppLanguageUiAction
import com.quare.bibleplanner.feature.applanguage.presentation.utils.applyAppLanguageLocale
import kotlinx.coroutines.flow.Flow

// Why: the picked language applies by recreating the activity, which only the native Android language screen does.
@Composable
internal fun AppLanguageActionCollector(actionsFlow: Flow<AppLanguageUiAction>) {
    val context = LocalContext.current
    ActionCollector(actionsFlow) { action ->
        when (action) {
            is AppLanguageUiAction.ApplyLanguage -> context.applyAppLanguageLocale(action.language)
        }
    }
}
