package com.quare.bibleplanner.feature.episodes.presentation.helper

import com.quare.bibleplanner.core.episodes.domain.usecase.GetEpisodeBookSlug
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.utils.locale.Language
import com.quare.bibleplanner.core.utils.locale.toLocaleTag
import kotlin.time.Duration

/*
 * Why: the link an episode is shared with, https://www.bibleplanner.app/e/<book>/<number>?t=<seconds>&lang=<tag>, in
 * the format EpisodeShareLinkParser reads back. lang is the sharer's app language, which the preview is drawn in; t is
 * the position in whole seconds, left out at the episode's start, where the link opens anyway.
 */
internal class EpisodeShareLinkBuilder(
    private val getEpisodeBookSlug: GetEpisodeBookSlug,
) {
    fun build(
        bookId: BookId,
        episodeNumber: Int,
        language: Language,
        position: Duration?,
    ): String {
        val startSeconds = position?.inWholeSeconds?.takeIf { seconds -> seconds > 0 }
        val parameters = listOfNotNull(
            startSeconds?.let { seconds -> "${EpisodeShareLinkFormat.START_PARAMETER}=$seconds" },
            "${EpisodeShareLinkFormat.LANGUAGE_PARAMETER}=${language.toLocaleTag()}",
        )
        return EpisodeShareLinkFormat.SITE +
            EpisodeShareLinkFormat.EPISODE_PATH +
            "${getEpisodeBookSlug(bookId)}/$episodeNumber?" +
            parameters.joinToString(separator = "&")
    }
}
