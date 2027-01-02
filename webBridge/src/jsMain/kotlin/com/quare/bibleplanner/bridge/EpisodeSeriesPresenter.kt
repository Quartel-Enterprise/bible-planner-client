@file:JsExport

package com.quare.bibleplanner.bridge

import com.quare.bibleplanner.core.model.route.EpisodeSeriesNavRoute
import com.quare.bibleplanner.core.presentation.bridge.ViewModelHolder
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeSeriesUiAction
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeSeriesUiEvent
import com.quare.bibleplanner.feature.episodes.presentation.viewmodel.EpisodeSeriesViewModel
import org.koin.core.parameter.parametersOf
import org.koin.mp.KoinPlatform

// Why: bookId is the BookId name ("GEN"); the presenter takes this object back, so TypeScript never builds a route.
class JsEpisodeSeriesRoute internal constructor(
    internal val route: EpisodeSeriesNavRoute,
) {
    val bookId: String get() = route.bookId
}

/*
 * Why: TypeScript can't use the sealed EpisodeSeriesUiState, so status is "loading", "loaded", "not_published",
 * "failed" or "app_check_failed" (App Check refused the app), and series holds the loaded series, null otherwise. failureCause is the connection's problem behind a
 * failure ("server", "offline", "unconfirmed", "slow_network"), null when it was something else.
 */
class JsEpisodeSeriesState internal constructor(
    val status: String,
    val failureCause: String?,
    val series: JsEpisodeSeries?,
)

/*
 * Why: the loaded series. bookId is the BookId name and bookName is already localized; percent is the whole share
 * listened, and continueAction is null when no episode can be played (none published in the app's languages).
 * pendingCelebrationEpisodeCount is the episode count to celebrate, until the screen reports it showed it.
 */
class JsEpisodeSeries internal constructor(
    val bookId: String,
    val bookName: String,
    val coverUrl: String?,
    val areCoverAnimationsEnabled: Boolean,
    val listenedCount: Int,
    val episodeCount: Int,
    val percent: Int,
    val isCompleted: Boolean,
    val pendingCelebrationEpisodeCount: Int?,
    val continueAction: JsSeriesContinue?,
    val parts: Array<JsEpisodePart>,
)

// Why: the episode the continue button plays; kind is "continue", "start" or "listen_again", which words the button.
class JsSeriesContinue internal constructor(
    val episodeNumber: Int,
    val kind: String,
)

/*
 * Why: titleKind is "introduction", "named" (title is the server's name for the part) or "range" (the part is named
 * by its episodes, firstEpisode to lastEpisode, in the languages the server doesn't title).
 */
class JsEpisodePart internal constructor(
    val titleKind: String,
    val title: String?,
    val firstEpisode: Int?,
    val lastEpisode: Int?,
    val rows: Array<JsEpisodeRow>,
)

/*
 * Why: an episode of the series. The chapters are null for one that covers none (a book's introduction), and
 * playback is "none", "loading", "playing" or "paused" while the player holds it.
 */
class JsEpisodeRow internal constructor(
    val number: Int,
    val title: String,
    val thumbnailUrl: String?,
    val firstChapter: Int?,
    val lastChapter: Int?,
    val durationMinutes: Int,
    val progressPercent: Int,
    val isFinished: Boolean,
    val isLocked: Boolean,
    val playback: String,
)

/*
 * Why: a book's series, the route the Episodes tab and a book's series card open. React reaches its ViewModel through
 * this presenter, which maps its state to exported types and clears its ViewModelHolder on dispose(). The ViewModel
 * navigates through the shared back stack itself (back, and the paywall of a locked episode).
 */
class EpisodeSeriesPresenter(
    route: JsEpisodeSeriesRoute,
) {
    private val holder = ViewModelHolder(EpisodeSeriesViewModel::class) {
        KoinPlatform.getKoin().get { parametersOf(route.route) }
    }

    fun observeState(onChange: (JsEpisodeSeriesState) -> Unit): JsWatch {
        val watch = holder.viewModel.stateWatcher.observe { state -> onChange(state.toJs()) }
        return JsWatch(watch::cancel)
    }

    // Why: an episode started from the series that couldn't play, once, which the web says in the app's snackbar.
    fun observePlaybackFailure(onFailure: () -> Unit): JsWatch {
        val watch = holder.viewModel.actionWatcher.observe { action ->
            when (action) {
                EpisodeSeriesUiAction.ShowPlaybackFailure -> onFailure()

                // Why: the web keeps no downloads, so no download of it can fail.
                is EpisodeSeriesUiAction.ShowDownloadFailure -> Unit
            }
        }
        return JsWatch(watch::cancel)
    }

    // Why: the ViewModel decides whether the episode plays, pauses or opens the paywall, and ignores an unknown number.
    fun handleEpisodeClick(episodeNumber: Int) {
        send(EpisodeSeriesUiEvent.OnEpisodeClick(episodeNumber))
    }

    fun handleContinueClick() {
        send(EpisodeSeriesUiEvent.OnContinueClick)
    }

    // Why: the series in a screen of its own goes back; beside the Episodes list it closes, and both pop it.
    fun handleBack() {
        send(EpisodeSeriesUiEvent.OnBackClick)
    }

    fun handleClose() {
        send(EpisodeSeriesUiEvent.OnCloseClick)
    }

    fun handleRetry() {
        send(EpisodeSeriesUiEvent.OnRetryClick)
    }

    // Why: isListened is what the row becomes; not listened clears every language and goes back to the start.
    fun handleListenedToggle(
        episodeNumber: Int,
        isListened: Boolean,
    ) {
        send(
            EpisodeSeriesUiEvent.OnListenedToggle(
                episodeNumber = episodeNumber,
                isListened = isListened,
            ),
        )
    }

    // Why: sent once the person closes the celebration, so one the page never drew stays pending.
    fun handleSeriesCompletedShown(episodeCount: Int) {
        send(EpisodeSeriesUiEvent.OnSeriesCompletedShown(episodeCount))
    }

    fun dispose() {
        holder.clear()
    }

    private fun send(event: EpisodeSeriesUiEvent) {
        holder.viewModel.onEvent(event)
    }
}
