package com.quare.bibleplanner.feature.episodes.presentation.helper

import com.quare.bibleplanner.core.chapterlistening.domain.episode.EpisodePlaybackController
import com.quare.bibleplanner.core.chapterlistening.domain.model.EpisodePlaybackRequestModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.EpisodePlaybackSessionModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.EpisodePlaybackStatusModel
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeModel
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsEventNames
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsParams
import com.quare.bibleplanner.core.provider.analytics.domain.usecase.TrackEvent
import com.quare.bibleplanner.core.utils.locale.Language
import kotlin.time.Duration.Companion.seconds

/*
 * Why: tapping the episode already loaded in the player resumes it; one already playing keeps playing where the tap
 * opens its player, and pauses where no player screen is drawn yet. Any other episode starts where the person stopped,
 * or where and in the language a share link asked for it (linkStarts), the first time it starts after the link.
 */
internal class EpisodePlaybackStarter(
    private val playbackController: EpisodePlaybackController,
    private val languagePicker: EpisodeLanguagePicker,
    private val isPlayerScreenAvailable: IsEpisodePlayerScreenAvailable,
    private val trackEvent: TrackEvent,
    private val linkStarts: EpisodeLinkStarts,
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
        // Why: taken before anything else, so no start of the episode leaves a link's start behind for a later one.
        val linkStart = linkStarts.takeOrNull(
            bookId = bookId,
            episodeNumber = episode.number,
        )
        val session = playbackController.state.value.session
        if (session != null && session.isOf(bookId, episode) && session.status in toggledStatuses) {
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
        val language = languagePicker.findPlaybackLanguageOrNull(
            episode = episode,
            preferredLanguage = linkStart?.language ?: preferredLanguage,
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
                // Why: a start past the end (a link's ?t= made for another language's take) starts where they stopped.
                startPosition = linkStart?.position?.takeIf { position -> position < details.durationSeconds.seconds },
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
