package com.quare.bibleplanner.core.connection.domain.usecase

import com.quare.bibleplanner.core.connection.domain.model.ConnectionFailureCause

// Why: a request nobody answered doesn't say which side failed, so this asks the device and the network.
fun interface DiagnoseMissingAnswer {
    suspend operator fun invoke(): ConnectionFailureCause
}
