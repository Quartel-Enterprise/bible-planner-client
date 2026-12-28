package com.quare.bibleplanner.core.provider.measurementprotocol

import co.touchlab.kermit.Severity

internal data class RecordedLog(
    val severity: Severity,
    val text: String,
)
