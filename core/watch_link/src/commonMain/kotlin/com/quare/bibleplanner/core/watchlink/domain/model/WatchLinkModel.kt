package com.quare.bibleplanner.core.watchlink.domain.model

import kotlin.time.Duration

data class WatchLinkModel(
    val code: String,
    val pollToken: String,
    val expiresIn: Duration,
    val pollInterval: Duration,
)
