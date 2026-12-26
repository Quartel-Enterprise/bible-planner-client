package com.quare.bibleplanner.windows.bridge.screen.day

import kotlinx.serialization.Serializable

// Why: what the completed date's editor starts from, and the last day it takes.
@Serializable
internal data class DatePickerState(
    val initialDate: String,
    val initialHour: Int,
    val initialMinute: Int,
    val latestDate: String,
)
