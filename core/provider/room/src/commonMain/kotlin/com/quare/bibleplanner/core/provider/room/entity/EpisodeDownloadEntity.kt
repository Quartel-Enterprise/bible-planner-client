package com.quare.bibleplanner.core.provider.room.entity

import androidx.room3.Entity

// Why: basePath is the episode's versioned folder (podcasts/<book>/<NN>/v<k>), which its files keep on the device.
@Entity(
    tableName = "episode_downloads",
    primaryKeys = ["book", "episode", "language"],
)
data class EpisodeDownloadEntity(
    val book: String,
    val episode: Int,
    val language: String,
    val version: Int,
    val basePath: String,
    val sizeBytes: Long,
    val downloadedAtEpochMillis: Long,
)
