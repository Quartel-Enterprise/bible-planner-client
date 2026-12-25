package com.quare.bibleplanner.windows.bridge.screen.readingplan

import kotlinx.serialization.Serializable

// Why: plannedReadDate is an ISO date ("2026-12-25"), which the app formats in its own language.
@Serializable
internal data class DayState(
    val number: Int,
    val globalIndex: Int,
    val isRead: Boolean,
    val isToday: Boolean,
    val isOverdue: Boolean,
    val isActive: Boolean,
    val isAccented: Boolean,
    val shouldShowYear: Boolean,
    val plannedReadDate: String?,
    val passages: List<PassageState>,
)
