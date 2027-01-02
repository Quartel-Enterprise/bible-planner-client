@file:JsExport

package com.quare.bibleplanner.bridge

import com.quare.bibleplanner.core.presentation.bridge.ViewModelHolder
import com.quare.bibleplanner.core.utils.locale.toLanguageOrNull
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeLinkModel
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeLinkUiEvent
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeLinkUiState
import com.quare.bibleplanner.feature.episodes.presentation.viewmodel.EpisodeLinkViewModel
import org.koin.core.parameter.parametersOf
import org.koin.mp.KoinPlatform

/*
 * Why: TypeScript can't use the sealed EpisodeLinkUiState, so status is "loading", "unavailable", "failed" (the
 * series couldn't load: handleRetryClick asks again), "app_check_failed" (the same, App Check refused the app),
 * "locked" or "opened",
 * and the locked episode's names are only filled while it is "locked" (introEpisodeNumber null when the book has no
 * free introduction). failureCause is the connection's problem behind a
 * failure ("server", "offline", "unconfirmed", "slow_network"), null when it was something else.
 */
class JsEpisodeLinkState internal constructor(
    val status: String,
    val failureCause: String?,
    val bookName: String?,
    val episodeNumber: Int?,
    val title: String?,
    val introEpisodeNumber: Int?,
)

/*
 * Why: an episode's share link (web.bibleplanner.app/e/<book>/<number>?t=<seconds>&lang=<tag>), which React reads from
 * the address and hands over as it came: the ViewModel checks the book and episode, opens the player on the shared back
 * stack, or holds the locked or unavailable state for React to draw. bookSlug is the media pipeline's slug ("genesis");
 * startSeconds and languageTag are null when the address has none, and a tag the app doesn't speak is ignored.
 */
class EpisodeLinkPresenter(
    bookSlug: String,
    episodeNumber: Int,
    startSeconds: Int?,
    languageTag: String?,
) {
    private val holder = ViewModelHolder(EpisodeLinkViewModel::class) {
        KoinPlatform.getKoin().get {
            parametersOf(
                EpisodeLinkModel(
                    bookSlug = bookSlug,
                    episodeNumber = episodeNumber,
                    startSeconds = startSeconds,
                    language = languageTag?.toLanguageOrNull(),
                ),
            )
        }
    }

    fun observeState(onChange: (JsEpisodeLinkState) -> Unit): JsWatch {
        val watch = holder.viewModel.stateWatcher.observe { state -> onChange(state.toJs()) }
        return JsWatch(watch::cancel)
    }

    fun handleProClick() {
        holder.viewModel.onEvent(EpisodeLinkUiEvent.OnProClick)
    }

    fun handleIntroClick() {
        holder.viewModel.onEvent(EpisodeLinkUiEvent.OnIntroClick)
    }

    fun handleRetryClick() {
        holder.viewModel.onEvent(EpisodeLinkUiEvent.OnRetryClick)
    }

    fun dispose() {
        holder.clear()
    }
}

private fun EpisodeLinkUiState.toJs(): JsEpisodeLinkState = when (this) {
    EpisodeLinkUiState.Loading -> createEmptyLinkState(status = "loading")

    EpisodeLinkUiState.Unavailable -> createEmptyLinkState(status = "unavailable")

    is EpisodeLinkUiState.Failed -> createEmptyLinkState(
        status = if (isAppCheckRejected) "app_check_failed" else "failed",
        failureCause = cause?.toJsKey(),
    )

    EpisodeLinkUiState.Opened -> createEmptyLinkState(status = "opened")

    is EpisodeLinkUiState.Locked -> JsEpisodeLinkState(
        status = "locked",
        failureCause = null,
        bookName = bookName,
        episodeNumber = episodeNumber,
        title = title,
        introEpisodeNumber = introEpisodeNumber,
    )
}

private fun createEmptyLinkState(
    status: String,
    failureCause: String? = null,
): JsEpisodeLinkState = JsEpisodeLinkState(
    status = status,
    failureCause = failureCause,
    bookName = null,
    episodeNumber = null,
    title = null,
    introEpisodeNumber = null,
)
