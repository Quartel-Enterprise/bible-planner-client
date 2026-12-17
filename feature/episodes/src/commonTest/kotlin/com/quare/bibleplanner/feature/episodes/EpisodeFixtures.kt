package com.quare.bibleplanner.feature.episodes

import com.quare.bibleplanner.core.chapterlistening.domain.model.EpisodePlaybackSessionModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.EpisodePlaybackStatusModel
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeFailureModel
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeLanguageDetailsModel
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeMediaModel
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeModel
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeProgressModel
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeSeriesModel
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeSeriesPartModel
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeTimelineModel
import com.quare.bibleplanner.core.episodes.domain.model.TimelineCueModel
import com.quare.bibleplanner.core.episodes.domain.model.TimelineLineModel
import com.quare.bibleplanner.core.episodes.domain.model.TimelinePartModel
import com.quare.bibleplanner.core.model.book.BookChapterModel
import com.quare.bibleplanner.core.model.book.BookDataModel
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.model.book.VerseModel
import com.quare.bibleplanner.core.utils.locale.Language
import com.quare.bibleplanner.feature.episodes.domain.model.EpisodeSeriesProgressModel
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

internal const val ENGLISH_DURATION_SECONDS = 600
internal const val PORTUGUESE_DURATION_SECONDS = 1200
private const val VERSE_COUNT = 31

internal fun languageDetails(
    title: String,
    durationSeconds: Int,
    thumbnailUrl: String? = null,
): EpisodeLanguageDetailsModel = EpisodeLanguageDetailsModel(
    title = title,
    durationSeconds = durationSeconds,
    thumbnailUrl = thumbnailUrl,
)

internal fun episode(
    number: Int,
    chapters: List<Int> = listOf(number),
    languages: Map<Language, EpisodeLanguageDetailsModel> = mapOf(
        Language.ENGLISH to languageDetails(
            title = "Episode $number",
            durationSeconds = ENGLISH_DURATION_SECONDS,
        ),
        Language.PORTUGUESE_BRAZIL to languageDetails(
            title = "Episodio $number",
            durationSeconds = PORTUGUESE_DURATION_SECONDS,
        ),
    ),
): EpisodeModel = EpisodeModel(
    number = number,
    chapters = chapters,
    version = 1,
    languages = languages,
)

internal fun thumbnailUrl(
    episode: Int,
    language: Language,
): String = "https://media.example.test/$episode/${language.name}/thumbnail.webp"

internal fun illustratedEpisode(number: Int): EpisodeModel = episode(
    number = number,
    languages = mapOf(
        Language.ENGLISH to languageDetails(
            title = "Episode $number",
            durationSeconds = ENGLISH_DURATION_SECONDS,
            thumbnailUrl = thumbnailUrl(
                episode = number,
                language = Language.ENGLISH,
            ),
        ),
        Language.PORTUGUESE_BRAZIL to languageDetails(
            title = "Episodio $number",
            durationSeconds = PORTUGUESE_DURATION_SECONDS,
            thumbnailUrl = thumbnailUrl(
                episode = number,
                language = Language.PORTUGUESE_BRAZIL,
            ),
        ),
    ),
)

internal fun progress(
    episode: Int,
    language: Language = Language.ENGLISH,
    positionSeconds: Double = 0.0,
    isFinished: Boolean = false,
    updatedAtEpochMillis: Long = 0,
): EpisodeProgressModel = EpisodeProgressModel(
    episode = episode,
    language = language,
    positionSeconds = positionSeconds,
    isFinished = isFinished,
    updatedAtEpochMillis = updatedAtEpochMillis,
)

internal fun part(
    title: String,
    firstEpisode: Int,
    lastEpisode: Int,
): EpisodeSeriesPartModel = EpisodeSeriesPartModel(
    id = "part-$firstEpisode",
    title = title,
    firstEpisode = firstEpisode,
    lastEpisode = lastEpisode,
)

internal fun series(
    bookId: BookId,
    episodes: List<EpisodeModel>,
    parts: List<EpisodeSeriesPartModel> = emptyList(),
    coverUrl: String? = null,
): EpisodeSeriesModel = EpisodeSeriesModel(
    bookId = bookId,
    episodeCount = episodes.size,
    parts = parts,
    episodes = episodes,
    coverUrl = coverUrl,
)

internal fun seriesProgress(
    bookId: BookId,
    episodes: List<EpisodeModel>,
    progress: List<EpisodeProgressModel> = emptyList(),
    parts: List<EpisodeSeriesPartModel> = emptyList(),
): EpisodeSeriesProgressModel = EpisodeSeriesProgressModel(
    series = series(
        bookId = bookId,
        episodes = episodes,
        parts = parts,
    ),
    progress = progress,
)

internal fun session(
    bookId: BookId,
    episode: Int,
    status: EpisodePlaybackStatusModel,
    failure: EpisodeFailureModel? = null,
    position: Duration = Duration.ZERO,
    language: Language = Language.ENGLISH,
    media: EpisodeMediaModel? = null,
    hasEndedBySleepTimer: Boolean = false,
): EpisodePlaybackSessionModel = EpisodePlaybackSessionModel(
    bookId = bookId,
    episode = episode,
    language = language,
    title = "Episode $episode",
    seriesTitle = bookId.name,
    media = media,
    position = position,
    duration = ENGLISH_DURATION_SECONDS.seconds,
    status = status,
    failure = failure,
    hasEndedBySleepTimer = hasEndedBySleepTimer,
)

internal fun line(
    number: Int,
    speakerId: String,
    startSeconds: Double,
    endSeconds: Double,
): TimelineLineModel = TimelineLineModel(
    number = number,
    speakerId = speakerId,
    startSeconds = startSeconds,
    endSeconds = endSeconds,
    text = "Line $number",
)

internal fun cue(
    startSeconds: Double,
    endSeconds: Double,
    speakerId: String?,
): TimelineCueModel = TimelineCueModel(
    startSeconds = startSeconds,
    endSeconds = endSeconds,
    text = "Cue at $startSeconds",
    speakerId = speakerId,
)

internal fun timeline(
    lines: List<TimelineLineModel>,
    cues: List<TimelineCueModel> = emptyList(),
    parts: List<TimelinePartModel> = emptyList(),
    speakers: Map<String, String> = mapOf(
        "guide" to "Guide",
        "curious" to "Curious",
    ),
): EpisodeTimelineModel = EpisodeTimelineModel(
    title = "Timeline",
    speakers = speakers,
    lines = lines,
    cues = cues,
    scenes = emptyList(),
    elements = emptyList(),
    parts = parts,
)

internal fun media(timeline: EpisodeTimelineModel): EpisodeMediaModel = EpisodeMediaModel(
    timeline = timeline,
    audioUrl = "https://example.test/audio.mp3",
    audioFilePath = null,
    subtitlesUrl = null,
    thumbnail = null,
    expiresAtEpochMillis = 0,
)

internal fun book(
    bookId: BookId,
    chapterCount: Int,
): BookDataModel = BookDataModel(
    id = bookId,
    chapters = (1..chapterCount).map { number ->
        BookChapterModel(
            number = number,
            verses = (1..VERSE_COUNT).map { verse ->
                VerseModel(
                    number = verse,
                    isRead = false,
                )
            },
            isRead = false,
            readUpdatedAt = null,
        )
    },
    isRead = false,
    isFavorite = false,
)
