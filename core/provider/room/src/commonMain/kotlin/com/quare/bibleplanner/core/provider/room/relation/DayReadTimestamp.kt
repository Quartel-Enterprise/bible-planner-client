package com.quare.bibleplanner.core.provider.room.relation

// Why: the plan screen observes the dates of every day, and Room rereads them on each write: without the notes.
data class DayReadTimestamp(
    val weekNumber: Int,
    val dayNumber: Int,
    val readingPlanType: String,
    val readTimestamp: Long,
)
