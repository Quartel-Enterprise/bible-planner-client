package com.quare.bibleplanner.windows.bridge.screen.completion

import kotlinx.datetime.LocalTime
import kotlinx.serialization.Serializable

// Why: time is null when the notifications aren't allowed, since none comes at any hour.
@Serializable
internal data class ReminderOfferState(
    val kind: ReminderOfferKind,
    val time: LocalTime?,
)
