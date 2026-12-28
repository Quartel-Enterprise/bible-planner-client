package com.quare.bibleplanner.core.provider.measurementprotocol

import kotlin.time.Instant

internal data class AnalyticsEvent(
    val name: String,
    val params: Map<String, Any>,
    val userProperties: Map<String, String>,
    val happenedAt: Instant,
)
