package com.quare.bibleplanner.feature.episodes.presentation.mapper

import com.quare.bibleplanner.core.chapterlistening.domain.model.EpisodePlaybackSessionModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.EpisodePlaybackStateModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.EpisodePlaybackStatusModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.ListeningSleepTimerModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.ListeningSleepTimerOption
import com.quare.bibleplanner.core.chapterlistening.domain.model.listeningSpeedOptions
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeModel
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeTimelineModel
import com.quare.bibleplanner.core.episodes.domain.model.TimelineFrameModel
import com.quare.bibleplanner.core.episodes.domain.resolver.TimelineResolver
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.utils.locale.Language
import com.quare.bibleplanner.feature.episodes.domain.model.BookSeriesModel
import com.quare.bibleplanner.feature.episodes.presentation.helper.EpisodeLanguagePicker
import com.quare.bibleplanner.feature.episodes.presentation.helper.findEpisodeAfterOrNull
import com.quare.bibleplanner.feature.episodes.presentation.helper.isLocked
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeNextUiModel
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodePlayerInputModel
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodePlayerLocalStateModel
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodePlayerStatus
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodePlayerUiState
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeSleepTimerUiModel
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeSubtitleUiModel
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeTranscriptLineUiModel
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds
import kotlin.time.DurationUnit

// Why: the player's state follows the playing session, so only an episode of this screen's book is drawn.
internal class EpisodePlayerUiStateMapper(
    private val timelineResolver: TimelineResolver,
    private val languagePicker: EpisodeLanguagePicker,
) {
    private val sleepTimerOptions: List<ListeningSleepTimerOption> = ListeningSleepTimerOption.entries

    // Why: the transcript only changes with the timeline, while the state is rebuilt several times a second.
    private var transcriptCache: Pair<EpisodeTimelineModel, List<EpisodeTranscriptLineUiModel>>? = null

    fun toUiState(
        bookId: BookId,
        playback: EpisodePlaybackStateModel,
        position: Duration,
        input: EpisodePlayerInputModel?,
        local: EpisodePlayerLocalStateModel,
    ): EpisodePlayerUiState {
        val session = playback.session
            ?.takeIf { session -> session.bookId == bookId && session.episode == local.episodeNumber }
            ?: return toWaitingState(
                bookId = bookId,
                input = input,
                local = local,
            )
        val series = (input?.bookSeries as? BookSeriesModel.Loaded)?.seriesProgress?.series
        val episode = series?.episodes?.find { candidate -> candidate.number == session.episode }
        val timeline = session.media?.timeline
        val frame = timeline?.let { safeTimeline ->
            timelineResolver.getFrameAt(
                timeline = safeTimeline,
                seconds = position.toDouble(DurationUnit.SECONDS),
            )
        }
        val speakers = timeline?.speakers.orEmpty()
        return EpisodePlayerUiState.Loaded(
            bookId = bookId,
            bookName = session.seriesTitle,
            episodeNumber = session.episode,
            episodeCount = series?.episodeCount,
            title = session.title,
            firstChapter = episode?.chapters?.minOrNull(),
            lastChapter = episode?.chapters?.maxOrNull(),
            status = session.status.toPlayerStatus(),
            failure = session.failure,
            position = position,
            duration = session.duration,
            mode = local.mode,
            frame = frame,
            subtitle = toSubtitleOrNull(
                frame = frame,
                speakers = speakers,
                local = local,
            ),
            speakerName = frame?.speakerId?.let(speakers::get),
            transcript = timeline?.let(::toTranscript).orEmpty(),
            currentLineNumber = frame?.lineNumber,
            isSubtitlesEnabled = local.isSubtitlesEnabled,
            isSpeakerNameShown = local.isSpeakerNameShown,
            language = session.language,
            languages = episode?.languages?.keys?.sortedBy(Language::ordinal) ?: listOf(session.language),
            speed = playback.speed,
            speedOptions = listeningSpeedOptions,
            sleepTimer = playback.sleepTimer.toUiModel(),
            openSheet = local.openSheet,
            nextEpisode = series?.findEpisodeAfterOrNull(session.episode)?.let { next ->
                toNextUiModel(
                    next = next,
                    session = session,
                    input = input,
                )
            },
            countdownSeconds = local.countdownSeconds,
        )
    }

    private fun toWaitingState(
        bookId: BookId,
        input: EpisodePlayerInputModel?,
        local: EpisodePlayerLocalStateModel,
    ): EpisodePlayerUiState {
        val bookSeries = input?.bookSeries
        val hasSeriesFailed = bookSeries is BookSeriesModel.Failed || bookSeries is BookSeriesModel.NotPublished
        if (input == null || !(local.hasCheckedPlayback || hasSeriesFailed)) return EpisodePlayerUiState.Loading
        val episode = (bookSeries as? BookSeriesModel.Loaded)
            ?.seriesProgress
            ?.series
            ?.episodes
            ?.find { candidate -> candidate.number == local.episodeNumber }
        val language = episode?.let { safeEpisode ->
            languagePicker.findLanguageOrNull(
                episode = safeEpisode,
                appLanguage = input.locale.language,
            )
        }
        return EpisodePlayerUiState.Stopped(
            bookName = input.locale.bookNames[bookId] ?: bookId.name,
            episodeNumber = local.episodeNumber,
            title = language?.let { safeLanguage -> episode.languages[safeLanguage]?.title },
        )
    }

    private fun toSubtitleOrNull(
        frame: TimelineFrameModel?,
        speakers: Map<String, String>,
        local: EpisodePlayerLocalStateModel,
    ): EpisodeSubtitleUiModel? {
        if (!local.isSubtitlesEnabled) return null
        val cue = frame?.cue ?: return null
        return EpisodeSubtitleUiModel(
            text = cue.text,
            speakerName = cue.speakerId?.takeIf { local.isSpeakerNameShown }?.let(speakers::get),
        )
    }

    private fun toTranscript(timeline: EpisodeTimelineModel): List<EpisodeTranscriptLineUiModel> {
        transcriptCache?.let { (cachedTimeline, lines) -> if (cachedTimeline === timeline) return lines }
        val lines = timeline.lines.map { line ->
            EpisodeTranscriptLineUiModel(
                number = line.number,
                speakerId = line.speakerId,
                speakerName = timeline.speakers[line.speakerId] ?: line.speakerId,
                start = line.startSeconds.seconds,
                text = line.text,
            )
        }
        transcriptCache = timeline to lines
        return lines
    }

    /*
     * Why: the next episode reads in the language this one plays in, when it is recorded in it, and otherwise in the
     * one it will play in, picked from the app's language as playing it does.
     */
    private fun toNextUiModel(
        next: EpisodeModel,
        session: EpisodePlaybackSessionModel,
        input: EpisodePlayerInputModel,
    ): EpisodeNextUiModel {
        val language = languagePicker.findPlaybackLanguageOrNull(
            episode = next,
            preferredLanguage = session.language,
            appLanguage = input.locale.language,
        )
        val details = language?.let(next.languages::get)
        return EpisodeNextUiModel(
            number = next.number,
            title = details?.title.orEmpty(),
            firstChapter = next.chapters.minOrNull(),
            lastChapter = next.chapters.maxOrNull(),
            durationMinutes = details
                ?.durationSeconds
                ?.seconds
                ?.inWholeMinutes
                ?.toInt() ?: 0,
            isLocked = next.isLocked(input.isPro),
        )
    }

    private fun EpisodePlaybackStatusModel.toPlayerStatus(): EpisodePlayerStatus = when (this) {
        EpisodePlaybackStatusModel.PREPARING -> EpisodePlayerStatus.LOADING
        EpisodePlaybackStatusModel.PLAYING -> EpisodePlayerStatus.PLAYING
        EpisodePlaybackStatusModel.PAUSED, EpisodePlaybackStatusModel.INTERRUPTED -> EpisodePlayerStatus.PAUSED
        EpisodePlaybackStatusModel.FINISHED -> EpisodePlayerStatus.ENDED
        EpisodePlaybackStatusModel.UNAVAILABLE -> EpisodePlayerStatus.FAILED
    }

    private fun ListeningSleepTimerModel.toUiModel(): EpisodeSleepTimerUiModel = when (this) {
        ListeningSleepTimerModel.Off -> toSleepTimer(
            selectedOption = ListeningSleepTimerOption.OFF,
            remaining = null,
        )

        is ListeningSleepTimerModel.Countdown -> toSleepTimer(
            selectedOption = option,
            remaining = remaining,
        )

        ListeningSleepTimerModel.EndOfChapter -> toSleepTimer(
            selectedOption = ListeningSleepTimerOption.END_OF_CHAPTER,
            remaining = null,
        )
    }

    private fun toSleepTimer(
        selectedOption: ListeningSleepTimerOption,
        remaining: Duration?,
    ): EpisodeSleepTimerUiModel = EpisodeSleepTimerUiModel(
        selectedOption = selectedOption,
        options = sleepTimerOptions,
        remaining = remaining,
    )
}
