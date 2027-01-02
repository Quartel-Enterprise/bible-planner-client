package com.quare.bibleplanner.nativeui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import com.quare.bibleplanner.android.designsystem.connection.ConnectionActions
import com.quare.bibleplanner.core.connection.domain.usecase.ObserveConnectionTrouble
import com.quare.bibleplanner.core.model.Navigator
import com.quare.bibleplanner.core.model.route.ConnectionTroubleNavRoute
import kotlinx.coroutines.flow.map
import org.koin.compose.koinInject
import software.quare.connectivity.NetworkConnectivityObserver

@Composable
internal fun rememberConnectionActions(): ConnectionActions {
    val navigator = koinInject<Navigator>()
    val connectivityObserver = koinInject<NetworkConnectivityObserver>()
    val observeConnectionTrouble = koinInject<ObserveConnectionTrouble>()
    return remember(navigator, connectivityObserver, observeConnectionTrouble) {
        ConnectionActions(
            isOnline = connectivityObserver.observe(),
            hasTrouble = observeConnectionTrouble().map { trouble -> trouble != null },
            openTrouble = { cause -> navigator.navigate(ConnectionTroubleNavRoute(causeName = cause.name)) },
        )
    }
}
