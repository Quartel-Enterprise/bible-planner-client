package com.quare.bibleplanner.feature.episodes.presentation.helper

import com.quare.bibleplanner.core.chapterlistening.domain.episode.EpisodePlaybackController
import com.quare.bibleplanner.core.chapterlistening.domain.model.EpisodePlaybackSessionModel
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeDownloadKeyModel
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeAnalyticsSources
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodePlayerInputModel
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodePlayerUiEvent
import kotlin.time.Duration

/*
 * Why: the player downloads and marks the episode on screen and the series' rows below it the way the series screen
 * does, each in the language its row shows, so the two screens never disagree on what a tap did.
 */
internal class EpisodePlayerSeriesActions(
    private val languagePicker: EpisodeLanguagePicker,
    private val downloadActions: EpisodeDownloadActions,
    private val listenedActions: EpisodeListenedActions,
    private val playbackController: EpisodePlaybackController,
) {
    // Why: the player's download and finished events, each for the episode on screen or a row of the series.
    suspend fun handle(
        event: EpisodePlayerUiEvent,
        input: EpisodePlayerInputModel,
        bookId: BookId,
    ) {
        when (event) {
            is EpisodePlayerUiEvent.OnDownloadClick -> download(
                input = input,
                bookId = bookId,
                episodeNumber = event.episodeNumber,
            )

            is EpisodePlayerUiEvent.OnCancelDownloadClick -> cancelDownload(
                input = input,
                bookId = bookId,
                episodeNumber = event.episodeNumber,
            )

            is EpisodePlayerUiEvent.OnDeleteDownloadClick -> deleteDownload(
                input = input,
                bookId = bookId,
                episodeNumber = event.episodeNumber,
            )

            is EpisodePlayerUiEvent.OnFinishedToggle -> toggleFinished(
                input = input,
                bookId = bookId,
                episodeNumber = event.episodeNumber,
                isFinished = event.isFinished,
            )

            else -> Unit
        }
    }

    private suspend fun download(
        input: EpisodePlayerInputModel,
        bookId: BookId,
        episodeNumber: Int,
    ) {
        val key = findDownloadKeyOrNull(
            input = input,
            bookId = bookId,
            episodeNumber = episodeNumber,
        ) ?: return
        downloadActions.download(
            key = key,
            isPro = input.isPro,
        )
    }

    private fun cancelDownload(
        input: EpisodePlayerInputModel,
        bookId: BookId,
        episodeNumber: Int,
    ) {
        findDownloadKeyOrNull(
            input = input,
            bookId = bookId,
            episodeNumber = episodeNumber,
        )?.let(downloadActions::cancel)
    }

    private suspend fun deleteDownload(
        input: EpisodePlayerInputModel,
        bookId: BookId,
        episodeNumber: Int,
    ) {
        val key = findDownloadKeyOrNull(
            input = input,
            bookId = bookId,
            episodeNumber = episodeNumber,
        ) ?: return
        downloadActions.delete(
            key = key,
            source = EpisodeAnalyticsSources.EPISODE_PLAYER,
        )
    }

    /*
     * Why: finished stays derived from the saved progress, so marking saves the episode as heard to the end and
     * unmarking clears it; the episode playing is marked in the language it plays, as hearing it to the end would.
     */
    private suspend fun toggleFinished(
        input: EpisodePlayerInputModel,
        bookId: BookId,
        episodeNumber: Int,
        isFinished: Boolean,
    ) {
        val episode = input.findEpisodeOrNull(episodeNumber) ?: return
        if (isFinished) {
            val language = findSessionOrNull(
                bookId = bookId,
                episodeNumber = episodeNumber,
            )?.language?.takeIf { language -> language in episode.languages }
                ?: languagePicker.findLanguageOrNull(
                    episode = episode,
                    appLanguage = input.locale.language,
                ) ?: return
            listenedActions.markListened(
                bookId = bookId,
                episodeNumber = episodeNumber,
                language = language,
                source = EpisodeAnalyticsSources.EPISODE_PLAYER,
            )
        } else {
            // Why: the player would otherwise go on from, and save again, the position the episode was sent back from.
            val session = findSessionOrNull(
                bookId = bookId,
                episodeNumber = episodeNumber,
            )
            if (session != null) playbackController.seekTo(Duration.ZERO)
            listenedActions.markNotListened(
                bookId = bookId,
                episodeNumber = episodeNumber,
                source = EpisodeAnalyticsSources.EPISODE_PLAYER,
            )
        }
    }

    private fun findSessionOrNull(
        bookId: BookId,
        episodeNumber: Int,
    ): EpisodePlaybackSessionModel? = playbackController.state.value.session
        ?.takeIf { session -> session.bookId == bookId && session.episode == episodeNumber }

    // Why: the same language the row's title and download state are shown in.
    private fun findDownloadKeyOrNull(
        input: EpisodePlayerInputModel,
        bookId: BookId,
        episodeNumber: Int,
    ): EpisodeDownloadKeyModel? {
        val episode = input.findEpisodeOrNull(episodeNumber) ?: return null
        val language = languagePicker.findLanguageOrNull(
            episode = episode,
            appLanguage = input.locale.language,
        ) ?: return null
        return EpisodeDownloadKeyModel(
            bookId = bookId,
            episode = episodeNumber,
            language = language,
        )
    }
}
