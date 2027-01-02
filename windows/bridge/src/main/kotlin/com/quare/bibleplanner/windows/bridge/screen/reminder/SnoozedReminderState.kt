package com.quare.bibleplanner.windows.bridge.screen.reminder

import kotlinx.datetime.LocalDateTime
import kotlinx.serialization.Serializable

// Why: the one put off comes at an hour of its own, while the planned ones share the chosen time.
@Serializable
internal data class SnoozedReminderState(
    val until: LocalDateTime,
    val reminder: PlannedReminderState,
)
