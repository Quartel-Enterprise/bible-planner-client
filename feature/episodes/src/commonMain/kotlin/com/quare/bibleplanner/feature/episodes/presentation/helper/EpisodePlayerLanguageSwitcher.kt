package com.quare.bibleplanner.feature.episodes.presentation.helper

import com.quare.bibleplanner.core.chapterlistening.domain.episode.EpisodePlaybackController
import com.quare.bibleplanner.core.chapterlistening.domain.model.EpisodePlaybackRequestModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.EpisodePlaybackSessionModel
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeLanguageDetailsModel
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeMediaResultModel
import com.quare.bibleplanner.core.episodes.domain.repository.EpisodesRepository
import com.quare.bibleplanner.core.episodes.domain.resolver.TimelineResolver
import com.quare.bibleplanner.core.utils.locale.Language
import kotlin.time.Duration.Companion.seconds
import kotlin.time.DurationUnit

/*
 * Why: the other language's recording runs at its own pace, so the episode goes back to the line being spoken rather
 * than to the same second; it keeps the second when the line can't be found there. It plays on only if it was playing,
 * and takes the files fetched here so the player doesn't fetch them again.
 */
internal class EpisodePlayerLanguageSwitcher(
    private val playbackController: EpisodePlaybackController,
    private val timelineResolver: TimelineResolver,
    private val episodesRepository: EpisodesRepository,
) {
    // Why: isStillPlaying says whether the session's episode still plays once the files are fetched.
    suspend fun switch(
        session: EpisodePlaybackSessionModel,
        details: EpisodeLanguageDetailsModel,
        language: Language,
        isStillPlaying: () -> Boolean,
    ) {
        val lineNumber = session.media
            ?.timeline
            ?.let { timeline ->
                timelineResolver.findLineAt(
                    timeline = timeline,
                    seconds = playbackController.currentPosition.toDouble(DurationUnit.SECONDS),
                )
            }?.number
        val media = (
            episodesRepository.fetchEpisodeMedia(
                bookId = session.bookId,
                episode = session.episode,
                language = language,
            ) as? EpisodeMediaResultModel.Success
        )?.media
        // Why: the episode may have moved on (the next one, a stop) while the files were fetched.
        if (!isStillPlaying()) return
        val lineStart = if (media != null && lineNumber != null) {
            timelineResolver.startOfLine(
                timeline = media.timeline,
                lineNumber = lineNumber,
            )
        } else {
            null
        }
        playbackController.startEpisode(
            EpisodePlaybackRequestModel(
                bookId = session.bookId,
                episode = session.episode,
                language = language,
                title = details.title,
                seriesTitle = session.seriesTitle,
                duration = details.durationSeconds.seconds,
                startPosition = lineStart?.seconds ?: playbackController.currentPosition,
                media = media,
                shouldPlay = session.isPlaying,
            ),
        )
    }
}
