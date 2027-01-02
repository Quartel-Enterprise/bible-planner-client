package com.quare.bibleplanner.nativeui

import com.quare.bibleplanner.core.connection.domain.model.ConnectionFailureCause
import com.quare.bibleplanner.core.connection.domain.usecase.ObserveConnectionFixed
import com.quare.bibleplanner.core.model.Navigator
import com.quare.bibleplanner.core.model.route.ConnectionTroubleNavRoute
import com.quare.bibleplanner.core.presentation.bridge.FlowWatcher
import kotlinx.coroutines.MainScope
import org.koin.mp.KoinPlatform

// Why: any SwiftUI screen's failure opens the page about the connection and hears it come back.
object NativeConnection {
    private val scope = MainScope()

    fun openTrouble(cause: ConnectionFailureCause) {
        KoinPlatform.getKoin().get<Navigator>().navigate(ConnectionTroubleNavRoute(causeName = cause.name))
    }

    fun createFixedWatcher(
        cause: ConnectionFailureCause,
        isRetryCostly: Boolean,
    ): FlowWatcher<Unit> = FlowWatcher(
        flow = KoinPlatform.getKoin().get<ObserveConnectionFixed>()(
            cause = cause,
            isRetryCostly = isRetryCostly,
        ),
        scope = scope,
    )
}
