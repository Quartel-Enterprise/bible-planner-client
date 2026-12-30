package com.quare.bibleplanner.core.episodes.domain.model

import com.quare.bibleplanner.core.utils.locale.Language

// Why: chapters is the first to the last chapter the episode covers, null for one that covers none (an introduction).
data class EpisodeModel(
    val number: Int,
    val chapters: IntRange?,
    val version: Int,
    // Why: the episode's picture with no text on it, one for every language; null for an episode published without one.
    val drawingUrl: String?,
    val languages: Map<Language, EpisodeLanguageDetailsModel>,
)
