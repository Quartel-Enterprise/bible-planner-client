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

// Why: the episode already loaded in the player pauses or resumes; any other one starts where the person stopped.
internal class EpisodePlaybackStarter(
    private val playbackController: EpisodePlaybackController,
    private val languagePicker: EpisodeLanguagePicker,
    private val trackEvent: TrackEvent,
) {
    private val toggledStatuses = setOf(
        EpisodePlaybackStatusModel.PREPARING,
        EpisodePlaybackStatusModel.PLAYING,
        EpisodePlaybackStatusModel.PAUSED,
        EpisodePlaybackStatusModel.INTERRUPTED,
    )

    // Why: true when an episode starts or resumes, so the screen knows to watch it for a failure to play.
    fun start(
        bookId: BookId,
        seriesTitle: String,
        episode: EpisodeModel,
        appLanguage: Language,
        preferredLanguage: Language?,
    ): Boolean {
        val session = playbackController.state.value.session
        if (session != null && session.isOf(bookId, episode) && session.status in toggledStatuses) {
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
                startPosition = null,
            ),
        )
        return true
    }

    private fun EpisodePlaybackSessionModel.isOf(
        bookId: BookId,
        episode: EpisodeModel,
    ): Boolean = this.bookId == bookId && this.episode == episode.number
}
