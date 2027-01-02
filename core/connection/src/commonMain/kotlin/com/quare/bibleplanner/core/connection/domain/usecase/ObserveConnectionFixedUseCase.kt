package com.quare.bibleplanner.core.connection.domain.usecase

import com.quare.bibleplanner.core.connection.domain.model.ConnectionFailureCause
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.dropWhile
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.map
import software.quare.connectivity.NetworkConnectivityObserver

internal class ObserveConnectionFixedUseCase(
    private val networkConnectivityObserver: NetworkConnectivityObserver,
    private val observeConnectionTrouble: ObserveConnectionTrouble,
) : ObserveConnectionFixed {
    override fun invoke(cause: ConnectionFailureCause): Flow<Unit> = observeIsWorking(cause)
        .dropWhile { isWorking -> isWorking }
        .filter { isWorking -> isWorking }
        .map { }

    private fun observeIsWorking(cause: ConnectionFailureCause): Flow<Boolean> =
        if (cause == ConnectionFailureCause.OFFLINE || cause == ConnectionFailureCause.CAPTIVE_PORTAL) {
            networkConnectivityObserver.observe()
        } else {
            observeConnectionTrouble().map { trouble -> trouble == null }
        }
}
