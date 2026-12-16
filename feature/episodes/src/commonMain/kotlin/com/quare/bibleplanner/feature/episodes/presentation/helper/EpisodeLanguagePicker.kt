package com.quare.bibleplanner.feature.episodes.presentation.helper

import com.quare.bibleplanner.core.episodes.domain.model.EpisodeDownloadKeyModel
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeModel
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeSeriesModel
import com.quare.bibleplanner.core.model.book.BookId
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

    /*
     * Why: a series' cover is its own picture with no text, so the list doesn't repeat one title on every row; a series
     * published without one falls back to its first episode's thumbnail in the row's language.
     */
    fun findCoverUrlOrNull(
        series: EpisodeSeriesModel,
        appLanguage: Language,
    ): String? {
        series.coverUrl?.let { coverUrl -> return coverUrl }
        val episode = series.episodes.firstOrNull() ?: return null
        val language = findLanguageOrNull(
            episode = episode,
            appLanguage = appLanguage,
        ) ?: return null
        return episode.languages[language]?.thumbnailUrl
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

    // Why: an episode downloads in the language its row shows, on the series screen and in the player alike.
    fun findDownloadKeyOrNull(
        bookId: BookId,
        episode: EpisodeModel,
        appLanguage: Language,
    ): EpisodeDownloadKeyModel? = findLanguageOrNull(
        episode = episode,
        appLanguage = appLanguage,
    )?.let { language ->
        EpisodeDownloadKeyModel(
            bookId = bookId,
            episode = episode.number,
            language = language,
        )
    }
}
