package com.quare.bibleplanner.core.episodes.domain.model

import com.quare.bibleplanner.core.utils.locale.Language

data class EpisodeModel(
    val number: Int,
    val chapters: List<Int>,
    val version: Int,
    val languages: Map<Language, EpisodeLanguageDetailsModel>,
)
