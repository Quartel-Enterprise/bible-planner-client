package com.quare.bibleplanner.feature.episodes.presentation.mapper

import com.quare.bibleplanner.core.episodes.domain.model.ContinueEpisodeKind
import com.quare.bibleplanner.core.episodes.domain.model.ContinueEpisodeModel
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeLanguageDetailsModel
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeSeriesProgressModel
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeSuggestionModel
import com.quare.bibleplanner.core.episodes.domain.model.calculateMinutes
import com.quare.bibleplanner.core.episodes.domain.model.isFree
import com.quare.bibleplanner.core.episodes.domain.model.isLocked
import com.quare.bibleplanner.core.episodes.domain.resolver.EpisodeLanguagePicker
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.utils.locale.Language
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeLocaleModel
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodesContinueUiModel
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodesProContinuationUiModel

// Why: the first card of the Episodes tab, from what the selector picked among every series.
internal class EpisodesContinueMapper(
    private val languagePicker: EpisodeLanguagePicker,
    private val rowMapper: EpisodeRowMapper,
) {
    fun toUiModel(
        suggestion: EpisodeSuggestionModel,
        series: List<EpisodeSeriesProgressModel>,
        locale: EpisodeLocaleModel,
        isPro: Boolean,
    ): EpisodesContinueUiModel {
        val continueEpisode = suggestion.episode
        val episode = continueEpisode.episode
        val language = continueEpisode.findLanguageOrNull(locale)
        val details = language?.let(episode.languages::get)
        val progress = series
            .find { seriesProgress -> seriesProgress.series.bookId == continueEpisode.bookId }
            ?.progress
            .orEmpty()
        return EpisodesContinueUiModel(
            bookId = continueEpisode.bookId,
            bookName = locale.getBookName(continueEpisode.bookId),
            episodeNumber = episode.number,
            title = details?.title.orEmpty(),
            thumbnailUrl = details?.thumbnailUrl,
            progressPercent = rowMapper.calculateProgressPercent(
                episode = episode,
                progress = progress,
                language = language,
            ),
            durationMinutes = details?.let(EpisodeLanguageDetailsModel::calculateMinutes) ?: 0,
            kind = continueEpisode.kind,
            reason = suggestion.reason,
            isTabIntroduced = suggestion.hasHeardAnything,
            isFree = episode.isFree && !isPro,
            isLocked = episode.isLocked(isPro),
            isFinished = continueEpisode.kind == ContinueEpisodeKind.LISTEN_AGAIN,
            proContinuation = suggestion.proContinuation?.toProContinuation(locale),
        )
    }

    private fun ContinueEpisodeModel.toProContinuation(locale: EpisodeLocaleModel): EpisodesProContinuationUiModel =
        EpisodesProContinuationUiModel(
            bookId = bookId,
            bookName = locale.getBookName(bookId),
            episodeNumber = episode.number,
            title = findLanguageOrNull(locale)
                ?.let(episode.languages::get)
                ?.title
                .orEmpty(),
        )

    // Why: the card reads in the language the episode plays in, the one it was heard in when it was.
    private fun ContinueEpisodeModel.findLanguageOrNull(locale: EpisodeLocaleModel): Language? =
        languagePicker.findPlaybackLanguageOrNull(
            episode = episode,
            preferredLanguage = language,
            appLanguage = locale.language,
        )

    private fun EpisodeLocaleModel.getBookName(bookId: BookId): String = bookNames[bookId] ?: bookId.name
}
