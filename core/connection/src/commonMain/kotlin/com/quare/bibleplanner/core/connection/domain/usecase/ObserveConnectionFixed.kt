package com.quare.bibleplanner.core.connection.domain.usecase

import com.quare.bibleplanner.core.connection.domain.model.ConnectionFailureCause
import kotlinx.coroutines.flow.Flow

// Why: a failed screen says it tries again by itself, so it hears what failed work again, after having seen it not work.
fun interface ObserveConnectionFixed {
    operator fun invoke(cause: ConnectionFailureCause): Flow<Unit>
}
