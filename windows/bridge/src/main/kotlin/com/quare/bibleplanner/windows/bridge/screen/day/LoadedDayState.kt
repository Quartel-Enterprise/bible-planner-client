package com.quare.bibleplanner.windows.bridge.screen.day

import kotlinx.serialization.Serializable

/*
 * Why: dayIndex is the day's number in the whole plan, and readDate the completed date and time where the device is
 * ("2026-12-25T07:05"), null until the day is read.
 */
@Serializable
internal data class LoadedDayState(
    val dayIndex: Int,
    val weekNumber: Int,
    val isRead: Boolean,
    val plannedReadDate: String?,
    val readDate: String?,
    val completedPassagesCount: Int,
    val totalPassagesCount: Int,
    val notes: String,
    val passages: List<PassageRowState>,
    val datePicker: DatePickerState?,
)
