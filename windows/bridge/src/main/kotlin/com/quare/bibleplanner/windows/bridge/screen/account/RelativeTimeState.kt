package com.quare.bibleplanner.windows.bridge.screen.account

import kotlinx.datetime.LocalDate
import kotlinx.serialization.Serializable

// Why: count goes with the kinds that have an amount, and date with OnDate alone.
@Serializable
internal data class RelativeTimeState(
    val kind: RelativeTimeKind,
    val count: Int?,
    val date: LocalDate?,
)
