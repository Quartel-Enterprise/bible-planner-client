@file:JsExport

package com.quare.bibleplanner.bridge

import com.quare.bibleplanner.core.connection.data.ConnectionAnimations
import com.quare.bibleplanner.core.connection.domain.model.ConnectionIllustration
import com.quare.bibleplanner.core.connection.domain.model.toIllustration
import com.quare.bibleplanner.core.connection.domain.usecase.ObserveConnectionFixed
import com.quare.bibleplanner.core.model.Navigator
import com.quare.bibleplanner.core.model.route.ConnectionTroubleNavRoute
import com.quare.bibleplanner.core.presentation.bridge.FlowWatcher
import com.quare.bibleplanner.core.presentation.bridge.ViewModelHolder
import com.quare.bibleplanner.feature.connectiontrouble.presentation.model.ConnectionNoticeUiEvent
import com.quare.bibleplanner.feature.connectiontrouble.presentation.viewmodel.ConnectionNoticeViewModel
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.cancel
import org.koin.mp.KoinPlatform

/*
 * Why: what the whole page shares about the connection: the notice of an outage, which the app's snackbar shows once
 * with the cause's key, and what any screen's failure needs (its drawing, the page that explains it, and hearing the
 * connection come back).
 */
class ConnectionPresenter {
    private val holder = ViewModelHolder(ConnectionNoticeViewModel::class) { KoinPlatform.getKoin().get() }
    private val scope = MainScope()

    // Why: "session_lost" when the session ended without the person asking, which comes before any cause.
    fun observeNotice(onChange: (String?) -> Unit): JsWatch = holder.viewModel.stateWatcher.observeJs { state ->
        onChange(if (state.isSessionLost) SESSION_LOST_KEY else state.cause?.toJsKey())
    }

    fun handleFailureScreenChange(isShown: Boolean) {
        holder.viewModel.onEvent(ConnectionNoticeUiEvent.OnFailureScreenChange(isShown))
    }

    fun handleNoticeLoginClick() {
        holder.viewModel.onEvent(ConnectionNoticeUiEvent.OnLoginClick)
    }

    fun handleNoticeUnderstandClick() {
        holder.viewModel.onEvent(ConnectionNoticeUiEvent.OnUnderstandClick)
    }

    fun openTrouble(cause: String) {
        KoinPlatform.getKoin().get<Navigator>().navigate(
            ConnectionTroubleNavRoute(causeName = cause.toConnectionFailureCause().name),
        )
    }

    fun observeFixed(
        cause: String,
        isRetryCostly: Boolean,
        onFixed: () -> Unit,
    ): JsWatch = FlowWatcher(
        flow = KoinPlatform.getKoin().get<ObserveConnectionFixed>()(
            cause = cause.toConnectionFailureCause(),
            isRetryCostly = isRetryCostly,
        ),
        scope = scope,
    ).observeJs { onFixed() }

    fun readAnimation(
        cause: String,
        isDark: Boolean,
    ): String = ConnectionAnimations.readJson(
        illustration = if (cause == NO_STORAGE_KEY) {
            ConnectionIllustration.NO_STORAGE
        } else {
            cause.toConnectionFailureCause().toIllustration()
        },
        isDark = isDark,
    )

    fun dispose() {
        scope.cancel()
        holder.clear()
    }
}
