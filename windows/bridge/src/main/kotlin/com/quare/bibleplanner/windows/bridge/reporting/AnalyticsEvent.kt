package com.quare.bibleplanner.windows.bridge.reporting

import kotlin.time.Instant

internal data class AnalyticsEvent(
    val name: String,
    val params: Map<String, Any>,
    val userProperties: Map<String, String>,
    val sessionId: Long,
    val happenedAt: Instant,
)
