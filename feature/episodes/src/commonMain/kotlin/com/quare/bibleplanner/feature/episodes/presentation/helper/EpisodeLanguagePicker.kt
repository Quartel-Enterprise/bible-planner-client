package com.quare.bibleplanner.feature.episodes.presentation.helper

import com.quare.bibleplanner.core.episodes.domain.model.EpisodeModel
import com.quare.bibleplanner.core.utils.locale.Language

// Why: an episode not recorded in the app's language plays in English, the language every series is made in first.
internal class EpisodeLanguagePicker {
    fun findLanguageOrNull(
        episode: EpisodeModel,
        appLanguage: Language,
    ): Language? = when {
        appLanguage in episode.languages -> appLanguage
        Language.ENGLISH in episode.languages -> Language.ENGLISH
        else -> episode.languages.keys.firstOrNull()
    }
}
