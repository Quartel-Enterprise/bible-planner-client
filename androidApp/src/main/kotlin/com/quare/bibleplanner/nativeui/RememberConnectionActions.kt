package com.quare.bibleplanner.nativeui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import com.quare.bibleplanner.android.designsystem.connection.ConnectionActions
import com.quare.bibleplanner.core.connection.domain.usecase.ObserveConnectionFixed
import com.quare.bibleplanner.core.model.Navigator
import com.quare.bibleplanner.core.model.route.ConnectionTroubleNavRoute
import org.koin.compose.koinInject

@Composable
internal fun rememberConnectionActions(): ConnectionActions {
    val navigator = koinInject<Navigator>()
    val observeConnectionFixed = koinInject<ObserveConnectionFixed>()
    return remember(navigator, observeConnectionFixed) {
        ConnectionActions(
            observeFixed = observeConnectionFixed,
            openTrouble = { cause -> navigator.navigate(ConnectionTroubleNavRoute(causeName = cause.name)) },
        )
    }
}
