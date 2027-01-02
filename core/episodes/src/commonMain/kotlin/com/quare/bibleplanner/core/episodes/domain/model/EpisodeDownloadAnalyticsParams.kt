package com.quare.bibleplanner.core.episodes.domain.model

import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsParams
import com.quare.bibleplanner.core.utils.locale.toLocaleTag

// Why: every event about a download names it alike, whoever sends it: the coordinator, a screen or a Live Activity.
fun EpisodeDownloadKeyModel.toAnalyticsParams(): Map<String, Any> = mapOf(
    AnalyticsParams.BOOK_ID to bookId.name.lowercase(),
    AnalyticsParams.EPISODE_NUMBER to episode,
    AnalyticsParams.LANGUAGE to language.toLocaleTag(),
)
