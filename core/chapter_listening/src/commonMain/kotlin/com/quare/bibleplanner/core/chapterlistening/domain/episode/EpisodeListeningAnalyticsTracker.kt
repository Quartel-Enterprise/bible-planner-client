package com.quare.bibleplanner.core.chapterlistening.domain.episode

import com.quare.bibleplanner.core.chapterlistening.domain.model.EpisodePlaybackSessionModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.listeningSpeedOptions
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsEventNames
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsParams
import com.quare.bibleplanner.core.provider.analytics.domain.usecase.TrackEvent
import com.quare.bibleplanner.core.utils.locale.toLocaleTag
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds
import kotlin.time.TimeMark
import kotlin.time.TimeSource

/*
 * Why: completion is measured on the player, so it counts with the screen off, the mini player or the lock screen.
 * A milestone fires only when playback itself moves across it: a step longer than the time since the last read could
 * have played is a seek (one the player may apply a read or two late), so it skips the milestones it jumps over.
 */
internal class EpisodeListeningAnalyticsTracker(
    private val trackEvent: TrackEvent,
    private val timeSource: TimeSource,
) {
    private val milestonePercents = listOf(25, 50, 75, 100)
    private val maxSpeed: Double = listeningSpeedOptions.max().toDouble()

    // Why: position reads are coarse on some players, so a step this much longer than the time allows still played.
    private val readMargin: Duration = 1.seconds

    // Why: a stream may end a few seconds short of the episode's listed length, and that end still counts as 100.
    private val endTolerance: Duration = 15.seconds

    private var hasTrackedStart = false
    private var lastPosition: Duration = Duration.ZERO
    private var lastReadMark: TimeMark = timeSource.markNow()
    private val reachedPercents = mutableSetOf<Int>()

    fun onPlayThroughStarted() {
        hasTrackedStart = false
        reachedPercents.clear()
    }

    // Why: a pause, call or retry keeps the live position, so what played since the last read is counted on resume.
    fun onPlaying(session: EpisodePlaybackSessionModel) {
        if (hasTrackedStart) {
            onPlayed(session)
            return
        }
        hasTrackedStart = true
        moveTo(session.position)
        trackEvent(
            name = AnalyticsEventNames.EPISODE_STARTED,
            params = toEpisodeParams(session) + (AnalyticsParams.START_PERCENT to startPercentOf(session)),
        )
    }

    fun onPlayed(session: EpisodePlaybackSessionModel) {
        if (!hasTrackedStart || session.duration <= Duration.ZERO) return
        val previous = lastPosition
        val mostPlayable = lastReadMark.elapsedNow() * maxSpeed + readMargin
        val position = session.position
        moveTo(position)
        if (position <= previous || position - previous > mostPlayable) return
        trackCrossed(
            session = session,
            previous = previous,
        )
    }

    // Why: the end is the listed length, which a stream may fall short of, so only a read near it counts the end.
    fun onEnded(session: EpisodePlaybackSessionModel) {
        if (!hasTrackedStart || session.duration <= Duration.ZERO) return
        val previous = lastPosition
        moveTo(session.duration)
        if (previous >= session.duration || session.duration - previous > endTolerance) return
        trackCrossed(
            session = session.copy(position = session.duration),
            previous = previous,
        )
    }

    fun onSought(position: Duration) {
        moveTo(position)
    }

    private fun moveTo(position: Duration) {
        lastPosition = position
        lastReadMark = timeSource.markNow()
    }

    private fun trackCrossed(
        session: EpisodePlaybackSessionModel,
        previous: Duration,
    ) {
        for (percent in milestonePercents) {
            val threshold = session.duration * percent / FULL_PERCENT
            if (percent in reachedPercents || threshold <= previous || threshold > session.position) continue
            reachedPercents += percent
            trackEvent(
                name = AnalyticsEventNames.EPISODE_MILESTONE_REACHED,
                params = toEpisodeParams(session) + (AnalyticsParams.PERCENT to percent),
            )
        }
    }

    private fun startPercentOf(session: EpisodePlaybackSessionModel): Int {
        if (session.duration <= Duration.ZERO) return 0
        return (session.position / session.duration * FULL_PERCENT).toInt().coerceIn(0, FULL_PERCENT)
    }

    private fun toEpisodeParams(session: EpisodePlaybackSessionModel): Map<String, Any> = mapOf(
        AnalyticsParams.BOOK_ID to session.bookId.name.lowercase(),
        AnalyticsParams.EPISODE_NUMBER to session.episode,
        AnalyticsParams.LANGUAGE to session.language.toLocaleTag(),
        AnalyticsParams.DURATION_SECONDS to session.duration.inWholeSeconds.toInt(),
    )

    private companion object {
        const val FULL_PERCENT = 100
    }
}
