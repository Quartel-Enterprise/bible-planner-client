package com.quare.bibleplanner.core.chapterlistening.domain.episode

import com.quare.bibleplanner.core.chapterlistening.domain.model.EpisodePlaybackSessionModel
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsEventNames
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsParams
import com.quare.bibleplanner.core.provider.analytics.domain.usecase.TrackEvent
import com.quare.bibleplanner.core.utils.locale.toLocaleTag
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

/*
 * Why: completion is measured on the player, so it counts with the screen off, the mini player or the lock screen.
 * A milestone fires only when playback itself moves across it: a seek, or a jump of the position, skips it.
 */
internal class EpisodeListeningAnalyticsTracker(
    private val trackEvent: TrackEvent,
) {
    private val milestonePercents = listOf(25, 50, 75, 100)

    // Why: a forward step longer than this between two position reads is a seek the player applied late.
    private val maxPlayedStep: Duration = 10.seconds

    private var hasTrackedStart = false
    private var lastPosition: Duration = Duration.ZERO
    private var pendingSeek: PendingEpisodeSeek? = null
    private val reachedPercents = mutableSetOf<Int>()

    fun onPlayThroughStarted() {
        hasTrackedStart = false
        pendingSeek = null
        reachedPercents.clear()
    }

    // Why: a pause, call or retry keeps the live position, so what played since the last read is counted on resume.
    fun onPlaying(session: EpisodePlaybackSessionModel) {
        if (hasTrackedStart) {
            onPlayed(session)
            return
        }
        hasTrackedStart = true
        lastPosition = session.position
        pendingSeek = null
        trackEvent(
            name = AnalyticsEventNames.EPISODE_STARTED,
            params = toEpisodeParams(session) + (AnalyticsParams.START_PERCENT to startPercentOf(session)),
        )
    }

    fun onPlayed(session: EpisodePlaybackSessionModel) {
        if (!hasTrackedStart || session.duration <= Duration.ZERO) return
        val position = session.position
        val previous = settledStartOrNull(position) ?: return
        lastPosition = position
        if (position <= previous || position - previous > maxPlayedStep) return
        for (percent in milestonePercents) {
            val threshold = session.duration * percent / FULL_PERCENT
            if (percent in reachedPercents || threshold <= previous || threshold > position) continue
            reachedPercents += percent
            trackEvent(
                name = AnalyticsEventNames.EPISODE_MILESTONE_REACHED,
                params = toEpisodeParams(session) + (AnalyticsParams.PERCENT to percent),
            )
        }
    }

    fun onSought(position: Duration) {
        pendingSeek = PendingEpisodeSeek(
            origin = pendingSeek?.origin ?: lastPosition,
            target = position,
        )
        lastPosition = position
    }

    /*
     * Why: a read still short of a forward seek is the player catching up, so it is skipped rather than counted. A
     * read past where a backward seek left played on from there, applied or not, so it counts from that place: a seek
     * back shorter than one read would otherwise never settle and stop every later milestone.
     */
    private fun settledStartOrNull(position: Duration): Duration? {
        val seek = pendingSeek ?: return lastPosition
        if (seek.target >= seek.origin) {
            if (position < seek.target) return null
            pendingSeek = null
            return seek.target
        }
        if (position >= seek.origin) {
            pendingSeek = seek.copy(origin = position)
            return seek.origin
        }
        pendingSeek = null
        return seek.target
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
