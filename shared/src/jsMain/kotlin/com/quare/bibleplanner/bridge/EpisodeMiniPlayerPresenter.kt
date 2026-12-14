@file:JsExport

package com.quare.bibleplanner.bridge

import com.quare.bibleplanner.core.presentation.bridge.ViewModelHolder
import com.quare.bibleplanner.feature.episodes.presentation.viewmodel.EpisodeMiniPlayerViewModel
import org.koin.mp.KoinPlatform

/*
 * Why: TypeScript can't read the player status enum or a BookId, so the episode crosses as plain values. status is the
 * EpisodePlayerStatus in lower case ("playing", "failed"), bookId the BookId name ("GEN"), remainingText the clock
 * text the other UIs show ("12:05"), and the artwork the first scene's URL, null until the episode's files load;
 * progress is null while the episode can't load.
 */
class JsEpisodeMiniPlayer internal constructor(
    val bookId: String,
    val episodeNumber: Int,
    val title: String,
    val seriesTitle: String,
    val artworkUrl: String?,
    val status: String,
    val progress: Double?,
    val remainingText: String,
)

/*
 * Why: the JS analogue of NativeViewModels.createEpisodeMiniPlayer(): the mini player the app keeps over every screen
 * while an episode plays. Its player is null while nothing plays, episodes are off, the episode player shows, or a
 * chapter holds the audio.
 */
class EpisodeMiniPlayerPresenter {
    private val holder = ViewModelHolder(EpisodeMiniPlayerViewModel::class) {
        KoinPlatform.getKoin().get()
    }

    fun observePlayer(onChange: (JsEpisodeMiniPlayer?) -> Unit): JsWatch {
        val watch = holder.viewModel.stateWatcher.observe { state -> onChange(state.player?.toJs()) }
        return JsWatch(watch::cancel)
    }

    // Why: the mini player's controls, by the keys toEpisodeMiniPlayerEvent reads.
    fun handleEvent(key: String) {
        toEpisodeMiniPlayerEvent(key)?.let(holder.viewModel::onEvent)
    }

    fun dispose() {
        holder.clear()
    }
}
