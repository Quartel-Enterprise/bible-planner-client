package com.quare.bibleplanner.windows.bridge.reporting

import co.touchlab.kermit.Severity

internal data class RecordedLog(
    val severity: Severity,
    val text: String,
)
