package com.quare.bibleplanner.android.feature.episodes.screenshots

import com.quare.bibleplanner.core.model.book.BookId

internal class SampleSeries(
    val bookId: BookId,
    val slug: String,
    val names: Map<String, String>,
    val episodeCount: Int,
    val listenedCount: Int,
)
