package com.quare.bibleplanner.core.connection.domain.usecase

import com.quare.bibleplanner.core.connection.domain.model.ConnectionFailureCause

// Why: null is a failure with another reason (a refusal, a bug), which no message about the connection explains.
fun interface FindConnectionFailureCause {
    suspend operator fun invoke(throwable: Throwable): ConnectionFailureCause?
}
