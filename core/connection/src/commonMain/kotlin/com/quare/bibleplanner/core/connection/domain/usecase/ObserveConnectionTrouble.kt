package com.quare.bibleplanner.core.connection.domain.usecase

import com.quare.bibleplanner.core.connection.domain.model.ConnectionTrouble
import kotlinx.coroutines.flow.Flow

fun interface ObserveConnectionTrouble {
    operator fun invoke(): Flow<ConnectionTrouble?>
}
