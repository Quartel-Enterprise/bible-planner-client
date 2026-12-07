@file:JsExport

package com.quare.bibleplanner.bridge

import com.quare.bibleplanner.core.presentation.bridge.ViewModelHolder
import com.quare.bibleplanner.feature.read.presentation.listening.miniplayer.ListeningMiniPlayerUiAction
import com.quare.bibleplanner.feature.read.presentation.listening.miniplayer.ListeningMiniPlayerViewModel
import org.koin.mp.KoinPlatform

/*
 * Why: the JS analogue of NativeViewModels.createListeningMiniPlayer(): the mini player the app keeps over every screen
 * while a chapter plays. Its player is null while nothing plays, listening is switched off, or a reader on top draws
 * its own.
 */
class ListeningMiniPlayerPresenter {
    private val holder = ViewModelHolder(ListeningMiniPlayerViewModel::class) {
        KoinPlatform.getKoin().get()
    }

    fun observePlayer(onChange: (JsListeningPlayer?) -> Unit): JsWatch {
        val watch = holder.viewModel.stateWatcher.observe { state -> onChange(state.player?.toJs()) }
        return JsWatch(watch::cancel)
    }

    fun observeSleepTimerEnded(onEnded: () -> Unit): JsWatch {
        val watch = holder.viewModel.actionWatcher.observe { action ->
            if (action == ListeningMiniPlayerUiAction.ShowSleepTimerEnded) onEnded()
        }
        return JsWatch(watch::cancel)
    }

    // Why: the mini player's controls, by the keys toMiniPlayerEvent reads.
    fun handleMiniPlayerEvent(key: String) {
        toMiniPlayerEvent(key)?.let(holder.viewModel::onEvent)
    }

    fun dispose() {
        holder.clear()
    }
}
