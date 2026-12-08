package com.quare.bibleplanner.core.provider.room.entity

import androidx.room3.Entity

@Entity(
    tableName = "episode_progress",
    primaryKeys = ["book", "episode", "language"],
)
data class EpisodeProgressEntity(
    val book: String,
    val episode: Int,
    val language: String,
    val positionSeconds: Double,
    val isFinished: Boolean,
    val updatedAtEpochMillis: Long,
    val isPendingSync: Boolean,
)
