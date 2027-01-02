package com.quare.bibleplanner.notification

import com.quare.bibleplanner.core.episodes.domain.model.EpisodeDownloadKeyModel
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.utils.locale.toLanguageOrNull
import com.quare.bibleplanner.core.utils.locale.toLocaleTag

// Why: book names have underscores, and language tags hyphens.
private const val SEPARATOR = "."
private const val PART_COUNT = 3

// Why: names a download in its Live Activity, whose buttons and link hand it back, also to a later launch.
internal fun EpisodeDownloadKeyModel.toDownloadId(): String = listOf(
    bookId.name,
    episode.toString(),
    language.toLocaleTag(),
).joinToString(SEPARATOR)

// Why: a Live Activity an older version left up may name a book or language this one no longer knows.
internal fun String.toEpisodeDownloadKeyOrNull(): EpisodeDownloadKeyModel? {
    val parts = split(SEPARATOR).takeIf { parts -> parts.size == PART_COUNT } ?: return null
    val (bookName, episode, languageTag) = parts
    return EpisodeDownloadKeyModel(
        bookId = BookId.entries.find { book -> book.name == bookName } ?: return null,
        episode = episode.toIntOrNull() ?: return null,
        language = languageTag.toLanguageOrNull() ?: return null,
    )
}
