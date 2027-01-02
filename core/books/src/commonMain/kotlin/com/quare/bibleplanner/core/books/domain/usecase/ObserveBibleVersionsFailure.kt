package com.quare.bibleplanner.core.books.domain.usecase

import com.quare.bibleplanner.core.connection.domain.model.ConnectionFailureCause
import kotlinx.coroutines.flow.Flow

fun interface ObserveBibleVersionsFailure {
    operator fun invoke(): Flow<ConnectionFailureCause?>
}
