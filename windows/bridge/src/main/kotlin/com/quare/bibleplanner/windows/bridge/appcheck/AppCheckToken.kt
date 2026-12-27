package com.quare.bibleplanner.windows.bridge.appcheck

import kotlin.time.Duration

internal data class AppCheckToken(
    val token: String,
    val lifetime: Duration,
)
