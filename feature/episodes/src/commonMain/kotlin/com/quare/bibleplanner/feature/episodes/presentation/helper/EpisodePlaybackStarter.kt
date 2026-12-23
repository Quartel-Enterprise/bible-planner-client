package com.quare.bibleplanner.feature.episodes.presentation.helper

import com.quare.bibleplanner.core.chapterlistening.domain.episode.EpisodePlaybackController
import com.quare.bibleplanner.core.chapterlistening.domain.model.EpisodePlaybackRequestModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.EpisodePlaybackSessionModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.EpisodePlaybackStatusModel
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeModel
import com.quare.bibleplanner.core.episodes.domain.resolver.EpisodeLanguagePicker
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsEventNames
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsParams
import com.quare.bibleplanner.core.provider.analytics.domain.usecase.TrackEvent
import com.quare.bibleplanner.core.utils.locale.Language
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

/*
 * Why: tapping the episode already loaded in the player resumes it; one already playing keeps playing where the tap
 * opens its player, and pauses where no player screen is drawn yet. Any other episode starts where the person stopped.
 */
internal class EpisodePlaybackStarter(
    private val playbackController: EpisodePlaybackController,
    private val languagePicker: EpisodeLanguagePicker,
    private val isPlayerScreenAvailable: IsEpisodePlayerScreenAvailable,
    private val trackEvent: TrackEvent,
) {
    private val toggledStatuses = setOf(
        EpisodePlaybackStatusModel.PREPARING,
        EpisodePlaybackStatusModel.PLAYING,
        EpisodePlaybackStatusModel.PAUSED,
        EpisodePlaybackStatusModel.INTERRUPTED,
    )

    // Why: true when the episode plays afterwards, so the screen opens its player and watches it.
    fun start(
        bookId: BookId,
        seriesTitle: String,
        episode: EpisodeModel,
        appLanguage: Language,
        preferredLanguage: Language?,
    ): Boolean {
        val session = playbackController.state.value.session
        if (session != null && isLoaded(bookId, episode)) {
            if (session.isPlaying && isPlayerScreenAvailable()) return true
            playbackController.togglePlayPause()
            trackEvent(
                name = AnalyticsEventNames.EPISODE_PLAYBACK_TOGGLED,
                params = mapOf(
                    AnalyticsParams.BOOK_ID to bookId.name.lowercase(),
                    AnalyticsParams.EPISODE_NUMBER to episode.number,
                    AnalyticsParams.IS_PLAYING to !session.isPlaying,
                ),
            )
            // Why: resuming can fail to load (offline, expired grant), so the screen watches it as it does a new start.
            return !session.isPlaying
        }
        return startAt(
            bookId = bookId,
            seriesTitle = seriesTitle,
            episode = episode,
            appLanguage = appLanguage,
            preferredLanguage = preferredLanguage,
            position = null,
        )
    }

    // Why: whether the episode is loaded in the player to go on (playing, paused, loading), not ended or failed.
    fun isLoaded(
        bookId: BookId,
        episode: EpisodeModel,
    ): Boolean {
        val session = playbackController.state.value.session ?: return false
        return session.isOf(bookId, episode) && session.status in toggledStatuses
    }

    /*
     * Why: a share link's episode already loaded to go on keeps its language and only moves to the link's point within
     * its take; any other starts afresh there. True when it plays (or stays loaded).
     */
    fun startFromLink(
        bookId: BookId,
        seriesTitle: String,
        episode: EpisodeModel,
        appLanguage: Language,
        preferredLanguage: Language?,
        position: Duration?,
    ): Boolean {
        val session = playbackController.state.value.session
        if (session != null && isLoaded(bookId, episode)) {
            position?.takeIf { linkPosition -> linkPosition < session.duration }?.let(playbackController::seekTo)
            return true
        }
        return startAt(
            bookId = bookId,
            seriesTitle = seriesTitle,
            episode = episode,
            appLanguage = appLanguage,
            preferredLanguage = preferredLanguage,
            position = position,
        )
    }

    /*
     * Why: starts the episode afresh at position (a share link's), or where the person stopped when it is null or past
     * the end of the take that plays, which a link made from another language's take may be. True when it plays.
     */
    fun startAt(
        bookId: BookId,
        seriesTitle: String,
        episode: EpisodeModel,
        appLanguage: Language,
        preferredLanguage: Language?,
        position: Duration?,
    ): Boolean {
        val language = languagePicker.findPlaybackLanguageOrNull(
            episode = episode,
            preferredLanguage = preferredLanguage,
            appLanguage = appLanguage,
        ) ?: return false
        val details = episode.languages.getValue(language)
        playbackController.startEpisode(
            EpisodePlaybackRequestModel(
                bookId = bookId,
                episode = episode.number,
                language = language,
                title = details.title,
                seriesTitle = seriesTitle,
                duration = details.durationSeconds.seconds,
                startPosition = position?.takeIf { start -> start < details.durationSeconds.seconds },
                media = null,
                shouldPlay = true,
            ),
        )
        return true
    }

    private fun EpisodePlaybackSessionModel.isOf(
        bookId: BookId,
        episode: EpisodeModel,
    ): Boolean = this.bookId == bookId && this.episode == episode.number
}
