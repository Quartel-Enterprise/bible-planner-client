package com.quare.bibleplanner.feature.episodes.presentation.helper

import com.quare.bibleplanner.core.episodes.domain.usecase.FindEpisodeBookId
import com.quare.bibleplanner.core.utils.locale.Language
import com.quare.bibleplanner.core.utils.locale.toLocaleTag
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeShareLinkModel
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeShareLinkParseResult

/*
 * Why: an episode's share link, https://www.bibleplanner.app/e/<book>/<number>?t=<seconds>&lang=<tag>, which the
 * native apps open as an App Link or a universal link. It is read once, here, for every platform: the book is one of the
 * media pipeline's slugs, the number has digits only and no padding, and a t or lang it can't use is dropped, since the
 * link still names its episode. Any other address isn't an episode link, and an /e/ address whose book or number can't
 * be one is invalid.
 */
internal class EpisodeShareLinkParser(
    private val findEpisodeBookId: FindEpisodeBookId,
) {
    private val numberPattern = Regex("^(0|[1-9][0-9]{0,3})$")
    private val secondsPattern = Regex("^[0-9]{1,5}$")

    fun parse(url: String): EpisodeShareLinkParseResult {
        val withoutFragment = url.substringBefore('#')
        val address = withoutFragment.substringBefore('?')
        val query = withoutFragment.substringAfter(
            delimiter = '?',
            missingDelimiterValue = "",
        )
        // Why: a scheme and host are case-insensitive, and the platforms hand the link over as it was written.
        val path = address
            .takeIf { candidate ->
                candidate.startsWith(
                    prefix = SITE,
                    ignoreCase = true,
                )
            }
            ?.substring(SITE.length)
            ?: return EpisodeShareLinkParseResult.NotEpisodeLink
        if (!path.startsWith(EPISODE_PATH)) return EpisodeShareLinkParseResult.NotEpisodeLink
        val parts = path.removePrefix(EPISODE_PATH).removeSuffix("/").split('/')
        val slug = parts.getOrNull(0)
        val number = parts.getOrNull(1)
        val bookId = slug?.let(findEpisodeBookId::invoke)
        if (parts.size != 2 || bookId == null || slug.lowercase() != slug || number == null ||
            !numberPattern.matches(number)
        ) {
            return EpisodeShareLinkParseResult.Invalid
        }
        val parameters = query.split('&').filter(String::isNotEmpty).associate { pair ->
            pair.substringBefore('=') to pair.substringAfter(
                delimiter = '=',
                missingDelimiterValue = "",
            )
        }
        return EpisodeShareLinkParseResult.Valid(
            EpisodeShareLinkModel(
                bookId = bookId,
                episodeNumber = number.toInt(),
                startSeconds = parameters[START_PARAMETER]?.takeIf(secondsPattern::matches)?.toInt(),
                language = parameters[LANGUAGE_PARAMETER]?.let { tag ->
                    Language.entries.firstOrNull { language -> language.toLocaleTag() == tag }
                },
            ),
        )
    }

    private companion object {
        const val SITE = "https://www.bibleplanner.app"
        const val EPISODE_PATH = "/e/"
        const val START_PARAMETER = "t"
        const val LANGUAGE_PARAMETER = "lang"
    }
}
