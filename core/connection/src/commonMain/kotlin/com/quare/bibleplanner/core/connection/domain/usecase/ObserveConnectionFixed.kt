package com.quare.bibleplanner.core.connection.domain.usecase

import com.quare.bibleplanner.core.connection.domain.model.ConnectionFailureCause
import kotlinx.coroutines.flow.Flow

// Why: a failed screen tries again by itself, so the person never has to reload it. Each emission is a moment to try.
fun interface ObserveConnectionFixed {
    operator fun invoke(
        cause: ConnectionFailureCause,
        // Why: an AI request costs money, so it is only repeated once the connection was seen to fail and come back.
        isRetryCostly: Boolean,
    ): Flow<Unit>
}
