package com.quare.bibleplanner.core.connection.domain.usecase

import com.quare.bibleplanner.core.connection.domain.model.NetworkProbeResult

fun interface ProbeNetwork {
    suspend operator fun invoke(): NetworkProbeResult
}
