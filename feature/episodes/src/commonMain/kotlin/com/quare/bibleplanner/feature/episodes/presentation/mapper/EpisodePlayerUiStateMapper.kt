package com.quare.bibleplanner.feature.episodes.presentation.mapper

import com.quare.bibleplanner.core.chapterlistening.domain.model.EpisodePlaybackSessionModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.EpisodePlaybackStateModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.EpisodePlaybackStatusModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.ListeningSleepTimerOption
import com.quare.bibleplanner.core.chapterlistening.domain.model.ListeningSpeed
import com.quare.bibleplanner.core.chapterlistening.domain.model.listeningSpeedOptions
import com.quare.bibleplanner.core.chapterlistening.domain.model.remainingOrNull
import com.quare.bibleplanner.core.chapterlistening.domain.model.selectedOption
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeModel
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeTimelineModel
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeVoteModel
import com.quare.bibleplanner.core.episodes.domain.model.TimelineFrameModel
import com.quare.bibleplanner.core.episodes.domain.resolver.TimelineResolver
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.utils.locale.Language
import com.quare.bibleplanner.feature.episodes.domain.model.BookSeriesModel
import com.quare.bibleplanner.feature.episodes.presentation.helper.EpisodeLanguagePicker
import com.quare.bibleplanner.feature.episodes.presentation.helper.EpisodeShareLinkBuilder
import com.quare.bibleplanner.feature.episodes.presentation.helper.SeriesProgressSummarizer
import com.quare.bibleplanner.feature.episodes.presentation.helper.findEpisodeOrNull
import com.quare.bibleplanner.feature.episodes.presentation.helper.findNextEpisodeOrNull
import com.quare.bibleplanner.feature.episodes.presentation.helper.findPreviousEpisodeOrNull
import com.quare.bibleplanner.feature.episodes.presentation.helper.isLocked
import com.quare.bibleplanner.feature.episodes.presentation.helper.loadedSeries
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeNextUiModel
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodePlayerInputModel
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodePlayerLocalStateModel
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodePlayerShortcut
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodePlayerShortcutUiModel
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodePlayerUiState
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeRowContextModel
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeRowDownload
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeRowUiModel
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeSleepTimerUiModel
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeSpeedControlUiModel
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeSubtitleUiModel
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeTimelinePartUiModel
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeTranscriptLineUiModel
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds
import kotlin.time.DurationUnit

// Why: the player's state follows the playing session, so only an episode of this screen's book is drawn.
internal class EpisodePlayerUiStateMapper(
    private val timelineResolver: TimelineResolver,
    private val languagePicker: EpisodeLanguagePicker,
    private val rowMapper: EpisodeRowMapper,
    private val progressSummarizer: SeriesProgressSummarizer,
    private val shareLinkBuilder: EpisodeShareLinkBuilder,
) {
    private val sleepTimerOptions: List<ListeningSleepTimerOption> = ListeningSleepTimerOption.entries

    // Why: one list for every state, so a tick of the position doesn't look like a change of the keys.
    private val shortcuts: List<EpisodePlayerShortcutUiModel> = EpisodePlayerShortcut.entries.map { shortcut ->
        EpisodePlayerShortcutUiModel(
            shortcut = shortcut,
            keys = shortcut.defaultKeys,
        )
    }

    // Why: the transcript only changes with the timeline, while the state is rebuilt several times a second.
    private var transcriptCache: Pair<EpisodeTimelineModel, List<EpisodeTranscriptLineUiModel>>? = null

    // Why: the parts, like the transcript, only change with the timeline.
    private var partsCache: Pair<EpisodeTimelineModel, List<EpisodeTimelinePartUiModel>>? = null

    // Why: the languages and the next episode only change with the series, the episode or its language, not each tick.
    private var detailsCache: EpisodeDetails? = null

    // Why: the series' rows follow the saved progress, downloads and the session, never the position of each tick.
    private var seriesCache: EpisodePlayerSeriesRows? = null

    private var shareLinkAtCache: ShareLinkAt? = null

    fun toUiState(
        bookId: BookId,
        playback: EpisodePlaybackStateModel,
        position: Duration,
        input: EpisodePlayerInputModel?,
        local: EpisodePlayerLocalStateModel,
        vote: EpisodeVoteModel?,
        pendingCelebrationEpisodeCount: Int?,
    ): EpisodePlayerUiState {
        val session = playback.session
            ?.takeIf { session -> session.bookId == bookId && session.episode == local.episodeNumber }
            ?: return toWaitingState(
                bookId = bookId,
                input = input,
                local = local,
            )
        val series = input?.loadedSeries
        val episode = input?.findEpisodeOrNull(session.episode)
        val details = getEpisodeDetails(
            bookId = bookId,
            input = input,
            session = session,
            episode = episode,
        )
        val timeline = session.media?.timeline
        val positionSeconds = position.toDouble(DurationUnit.SECONDS)
        val frame = timeline?.let { safeTimeline ->
            timelineResolver.getFrameAt(
                timeline = safeTimeline,
                seconds = positionSeconds,
            )
        }
        val speakers = timeline?.speakers.orEmpty()
        val seriesRows = getSeriesRows(
            bookId = bookId,
            input = input,
            session = session,
        )
        val currentRow = seriesRows.rows.find { row -> row.number == session.episode }
        return EpisodePlayerUiState.Loaded(
            bookId = bookId,
            bookName = session.seriesTitle,
            episodeNumber = session.episode,
            episodeCount = series?.episodeCount,
            finishedCount = seriesRows.finishedCount,
            title = session.title,
            firstChapter = episode?.chapters?.first,
            lastChapter = episode?.chapters?.last,
            status = session.status.toPlayerStatus(),
            failure = session.failure,
            position = position,
            duration = session.duration,
            isAudioOnly = local.isAudioOnly,
            isTranscriptOpen = local.isTranscriptOpen,
            frame = frame,
            subtitle = toSubtitleOrNull(
                frame = frame,
                speakers = speakers,
                local = local,
            ),
            speakerName = frame?.speakerId?.takeIf { local.isSpeakerNameShown }?.let(speakers::get),
            transcript = timeline?.let(::toTranscript).orEmpty(),
            currentLineNumber = frame?.lineNumber,
            timelineParts = timeline?.let(::toTimelineParts).orEmpty(),
            currentTimelinePartIndex = timeline?.let { safeTimeline ->
                timelineResolver.findPartIndexAt(
                    timeline = safeTimeline,
                    seconds = positionSeconds,
                )
            },
            isSubtitlesEnabled = local.isSubtitlesEnabled,
            isSpeakerNameShown = local.isSpeakerNameShown,
            isAutoPlayNextEnabled = local.isAutoPlayNextEnabled,
            isTheaterModeEnabled = local.isTheaterModeEnabled,
            language = session.language,
            languages = details.languages,
            speed = playback.speed,
            speedControl = toSpeedControl(playback.speed),
            sleepTimer = EpisodeSleepTimerUiModel(
                selectedOption = playback.sleepTimer.selectedOption,
                options = sleepTimerOptions,
                remaining = playback.sleepTimer.remainingOrNull,
            ),
            openSheet = local.openSheet,
            nextEpisode = details.nextEpisode,
            hasPreviousEpisode = details.hasPreviousEpisode,
            episodes = seriesRows.rows,
            isFinished = currentRow?.isFinished ?: false,
            vote = vote,
            download = currentRow?.download ?: EpisodeRowDownload.Hidden,
            countdownSeconds = local.countdownSeconds,
            shareLink = details.shareLink,
            // Why: an ended episode's position is its end, where a shared link would open on the ended stage.
            shareLinkAtPosition = position
                .takeIf { shown ->
                    shown.inWholeSeconds > 0 && session.status != EpisodePlaybackStatusModel.FINISHED
                }?.let { start ->
                    getShareLinkAt(
                        bookId = bookId,
                        details = details,
                        startSeconds = start.inWholeSeconds,
                    )
                },
            pendingCelebrationEpisodeCount = pendingCelebrationEpisodeCount,
            shortcuts = shortcuts,
        )
    }

    private fun getSeriesRows(
        bookId: BookId,
        input: EpisodePlayerInputModel?,
        session: EpisodePlaybackSessionModel,
    ): EpisodePlayerSeriesRows {
        val sessionWithoutPosition = session.copy(position = Duration.ZERO)
        seriesCache
            ?.takeIf { cached -> cached.input === input && cached.session == sessionWithoutPosition }
            ?.let { cached -> return cached }
        val seriesProgress = (input?.bookSeries as? BookSeriesModel.Loaded)?.seriesProgress
        val context = input?.let { safeInput ->
            EpisodeRowContextModel(
                bookId = bookId,
                progress = seriesProgress?.progress.orEmpty(),
                appLanguage = safeInput.locale.language,
                isPro = safeInput.isPro,
                session = sessionWithoutPosition,
                downloads = safeInput.downloads,
            )
        }
        val rows = if (seriesProgress == null || context == null) {
            emptyList()
        } else {
            // Why: a payload with a repeated episode still lists it once, as the series screen does.
            seriesProgress.series.episodes
                .distinctBy(EpisodeModel::number)
                .sortedBy(EpisodeModel::number)
                .map { episode ->
                    rowMapper.toRow(
                        episode = episode,
                        context = context,
                    )
                }
        }
        val seriesRows = EpisodePlayerSeriesRows(
            input = input,
            session = sessionWithoutPosition,
            rows = rows,
            finishedCount = seriesProgress?.let(progressSummarizer::calculateSummary)?.listenedCount,
        )
        seriesCache = seriesRows
        return seriesRows
    }

    private fun getEpisodeDetails(
        bookId: BookId,
        input: EpisodePlayerInputModel?,
        session: EpisodePlaybackSessionModel,
        episode: EpisodeModel?,
    ): EpisodeDetails {
        detailsCache
            ?.takeIf { cached -> cached.isFor(input, session) }
            ?.let { cached -> return cached }
        // Why: the sharer's app language, which the link's preview is drawn in; the audio's until the locale loads.
        val shareLanguage = input?.locale?.language ?: session.language
        val details = EpisodeDetails(
            input = input,
            episodeNumber = session.episode,
            language = session.language,
            languages = episode?.languages?.keys?.sortedBy(Language::ordinal) ?: listOf(session.language),
            shareLanguage = shareLanguage,
            shareLink = shareLinkBuilder.build(
                bookId = bookId,
                episodeNumber = session.episode,
                language = shareLanguage,
                position = null,
            ),
            nextEpisode = input?.let { safeInput ->
                safeInput.findNextEpisodeOrNull(session.episode)?.let { next ->
                    toNextUiModel(
                        next = next,
                        session = session,
                        input = safeInput,
                    )
                }
            },
            hasPreviousEpisode = input?.findPreviousEpisodeOrNull(session.episode) != null,
        )
        detailsCache = details
        return details
    }

    // Why: the position changes ten times a second, while the link starting at it changes once a second.
    private fun getShareLinkAt(
        bookId: BookId,
        details: EpisodeDetails,
        startSeconds: Long,
    ): String {
        shareLinkAtCache
            ?.takeIf { cached -> cached.shareLink == details.shareLink && cached.startSeconds == startSeconds }
            ?.let { cached -> return cached.link }
        val link = shareLinkBuilder.build(
            bookId = bookId,
            episodeNumber = details.episodeNumber,
            language = details.shareLanguage,
            position = startSeconds.seconds,
        )
        shareLinkAtCache = ShareLinkAt(
            shareLink = details.shareLink,
            startSeconds = startSeconds,
            link = link,
        )
        return link
    }

    private fun toWaitingState(
        bookId: BookId,
        input: EpisodePlayerInputModel?,
        local: EpisodePlayerLocalStateModel,
    ): EpisodePlayerUiState {
        val bookSeries = input?.bookSeries
        val hasSeriesFailed = bookSeries is BookSeriesModel.Failed || bookSeries is BookSeriesModel.NotPublished
        if (input == null || !(local.hasCheckedPlayback || hasSeriesFailed)) {
            return EpisodePlayerUiState.Loading(isTheaterModeEnabled = local.isTheaterModeEnabled)
        }
        val episode = input.findEpisodeOrNull(local.episodeNumber)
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
            isTheaterModeEnabled = local.isTheaterModeEnabled,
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

    private fun toTimelineParts(timeline: EpisodeTimelineModel): List<EpisodeTimelinePartUiModel> {
        partsCache?.let { (cachedTimeline, parts) -> if (cachedTimeline === timeline) return parts }
        val parts = timeline.parts.map { part ->
            EpisodeTimelinePartUiModel(
                lineNumber = part.lineNumber,
                title = part.title,
                start = part.startSeconds.seconds,
            )
        }
        partsCache = timeline to parts
        return parts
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
            firstChapter = next.chapters?.first,
            lastChapter = next.chapters?.last,
            durationMinutes = details
                ?.durationSeconds
                ?.seconds
                ?.inWholeMinutes
                ?.toInt() ?: 0,
            isLocked = next.isLocked(input.isPro),
        )
    }

    private fun toSpeedControl(speed: Float): EpisodeSpeedControlUiModel = EpisodeSpeedControlUiModel(
        presets = listeningSpeedOptions,
        min = ListeningSpeed.MIN,
        max = ListeningSpeed.MAX,
        step = ListeningSpeed.STEP,
        slower = ListeningSpeed.slowerOrNull(speed),
        faster = ListeningSpeed.fasterOrNull(speed),
    )
}

private class EpisodePlayerSeriesRows(
    val input: EpisodePlayerInputModel?,
    val session: EpisodePlaybackSessionModel,
    val rows: List<EpisodeRowUiModel>,
    val finishedCount: Int?,
)

private class EpisodeDetails(
    val input: EpisodePlayerInputModel?,
    val episodeNumber: Int,
    val language: Language,
    val languages: List<Language>,
    val shareLanguage: Language,
    val shareLink: String,
    val nextEpisode: EpisodeNextUiModel?,
    val hasPreviousEpisode: Boolean,
) {
    fun isFor(
        input: EpisodePlayerInputModel?,
        session: EpisodePlaybackSessionModel,
    ): Boolean = this.input === input && episodeNumber == session.episode && language == session.language
}

private class ShareLinkAt(
    val shareLink: String,
    val startSeconds: Long,
    val link: String,
)
