package com.quare.bibleplanner.core.watch.presentation.day

sealed interface WatchDayUiState {
    data object Loading : WatchDayUiState

    data class Loaded(
        val dayIndex: Int,
        val passages: List<WatchDayPassageModel>,
        val readDays: Int,
        val totalDays: Int,
        val versionId: String,
        val lastSyncTimestamp: Long?,
    ) : WatchDayUiState {
        val readPassages: Int = passages.count { row -> row.passage.isRead }
        val remainingDays: Int = totalDays - readDays
    }
}
