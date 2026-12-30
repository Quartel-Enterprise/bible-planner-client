package com.quare.bibleplanner.core.provider.appcheck.exchange

import kotlin.time.Duration

data class AppCheckToken(
    val token: String,
    val lifetime: Duration,
)
