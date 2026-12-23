package com.quare.bibleplanner.core.provider.analytics.domain.model

fun DestinationType.toAnalyticsValue(): String = name.lowercase()
