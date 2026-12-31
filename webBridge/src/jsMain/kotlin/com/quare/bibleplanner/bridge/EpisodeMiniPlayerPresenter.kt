@file:JsExport

package com.quare.bibleplanner.bridge

import com.quare.bibleplanner.core.presentation.bridge.ViewModelHolder
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeMiniPlayerDragModel
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeMiniPlayerPlacement
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeMiniPlayerUiEvent
import com.quare.bibleplanner.feature.episodes.presentation.viewmodel.EpisodeMiniPlayerViewModel
import org.koin.mp.KoinPlatform

/*
 * Why: TypeScript can't read the player status enum or a BookId, so the episode crosses as plain values. status is the
 * EpisodePlayerStatus in lower case ("playing", "failed"), bookId the BookId name ("GEN"), and scenes the stage's
 * pictures on at the position, empty until the episode's files load and with isAudioOnly, the player's "Audio only",
 * which shows thumbnailUrl (the picture the playing episode came with) instead; progress is null while the episode
 * can't load.
 */
class JsEpisodeMiniPlayer internal constructor(
    val bookId: String,
    val episodeNumber: Int,
    val title: String,
    val seriesTitle: String,
    val scenes: Array<JsEpisodeScene>,
    val isAudioOnly: Boolean,
    val thumbnailUrl: String?,
    val status: String,
    val progress: Double?,
)

/*
 * Why: where the video rests, as plain values: corner is the EpisodeMiniPlayerCorner in lower case ("bottom_end"), start
 * and end following the language's direction; isDocked a video flung past that side, shown as a small tab.
 */
class JsEpisodeMiniPlayerPlacement internal constructor(
    val corner: String,
    val isDocked: Boolean,
)

/*
 * Why: the JS analogue of NativeViewModels.createEpisodeMiniPlayer(): the mini player the app keeps over every screen
 * while an episode plays. Its player is null while nothing plays, the episode player shows, or a chapter holds the
 * audio.
 */
class EpisodeMiniPlayerPresenter {
    private val holder = ViewModelHolder(EpisodeMiniPlayerViewModel::class) {
        KoinPlatform.getKoin().get()
    }

    fun observePlayer(onChange: (JsEpisodeMiniPlayer?) -> Unit): JsWatch {
        val watch = holder.viewModel.stateWatcher.observe { state -> onChange(state.player?.toJs()) }
        return JsWatch(watch::cancel)
    }

    fun observePlacement(onChange: (JsEpisodeMiniPlayerPlacement) -> Unit): JsWatch {
        var shownPlacement: EpisodeMiniPlayerPlacement? = null
        val watch = holder.viewModel.stateWatcher.observe { state ->
            // Why: the state comes ten times a second while an episode plays; the place changes only when it moves.
            if (state.placement == shownPlacement) return@observe
            shownPlacement = state.placement
            onChange(
                JsEpisodeMiniPlayerPlacement(
                    corner = state.placement.corner.name
                        .lowercase(),
                    isDocked = state.placement.isDocked,
                ),
            )
        }
        return JsWatch(watch::cancel)
    }

    // Why: a drag of the video let go, in CSS pixels within the room the slot leaves it (EpisodeMiniPlayerDragModel).
    fun handleDragEnd(
        centerX: Double,
        centerY: Double,
        velocityX: Double,
        velocityY: Double,
        areaWidth: Double,
        areaHeight: Double,
        videoWidth: Double,
        isRightToLeft: Boolean,
    ) {
        holder.viewModel.onEvent(
            EpisodeMiniPlayerUiEvent.OnDragEnd(
                EpisodeMiniPlayerDragModel(
                    centerX = centerX.toFloat(),
                    centerY = centerY.toFloat(),
                    velocityX = velocityX.toFloat(),
                    velocityY = velocityY.toFloat(),
                    areaWidth = areaWidth.toFloat(),
                    areaHeight = areaHeight.toFloat(),
                    videoWidth = videoWidth.toFloat(),
                    isRightToLeft = isRightToLeft,
                ),
            ),
        )
    }

    // Why: the mini player's controls, by the keys toEpisodeMiniPlayerEvent reads.
    fun handleEvent(key: String) {
        toEpisodeMiniPlayerEvent(key)?.let(holder.viewModel::onEvent)
    }

    fun dispose() {
        holder.clear()
    }
}
