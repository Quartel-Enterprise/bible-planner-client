package com.quare.bibleplanner.android.feature.paymentfailed

import androidx.compose.ui.platform.LocalUriHandler
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.scene.DialogSceneStrategy
import com.quare.bibleplanner.android.designsystem.action.ActionCollector
import com.quare.bibleplanner.android.designsystem.theme.ExpressiveTheme
import com.quare.bibleplanner.core.model.route.PaymentFailedNavRoute
import com.quare.bibleplanner.feature.paymentfailed.presentation.model.PaymentFailedUiAction
import com.quare.bibleplanner.feature.paymentfailed.presentation.viewmodel.PaymentFailedViewModel
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

internal fun PaymentFailedNavRoute.toNavEntry(): NavEntry<NavKey> = NavEntry(
    key = this,
    metadata = DialogSceneStrategy.dialog(),
) {
    val viewModel = koinViewModel<PaymentFailedViewModel> { parametersOf(this) }
    val uriHandler = LocalUriHandler.current
    ActionCollector(viewModel.uiAction) { uiAction ->
        when (uiAction) {
            // Why: openUri throws when nothing on the device opens the page, such as a profile with no browser.
            is PaymentFailedUiAction.OpenLink -> runCatching { uriHandler.openUri(uiAction.url) }
        }
    }
    ExpressiveTheme {
        PaymentFailedContent(
            route = this,
            onEvent = viewModel::onEvent,
        )
    }
}
