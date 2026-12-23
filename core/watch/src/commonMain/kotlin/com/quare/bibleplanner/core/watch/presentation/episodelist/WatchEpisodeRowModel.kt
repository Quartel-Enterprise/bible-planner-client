package com.quare.bibleplanner.core.watch.presentation.episodelist

data class WatchEpisodeRowModel(
    val number: Int,
    val title: String,
    val minutes: Int,
    val status: WatchEpisodeRowStatus,
)
