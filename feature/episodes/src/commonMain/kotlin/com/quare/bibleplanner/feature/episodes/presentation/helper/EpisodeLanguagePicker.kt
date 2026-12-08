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

    // Why: an episode heard partway resumes in the language it was heard in, while it is still recorded in it.
    fun findPlaybackLanguageOrNull(
        episode: EpisodeModel,
        preferredLanguage: Language?,
        appLanguage: Language,
    ): Language? = preferredLanguage?.takeIf { language -> language in episode.languages } ?: findLanguageOrNull(
        episode = episode,
        appLanguage = appLanguage,
    )
}
