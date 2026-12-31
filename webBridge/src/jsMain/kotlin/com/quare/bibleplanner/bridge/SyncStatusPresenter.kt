@file:JsExport

package com.quare.bibleplanner.bridge

import com.quare.bibleplanner.core.presentation.bridge.ViewModelHolder
import com.quare.bibleplanner.feature.syncstatus.presentation.viewmodel.SyncStatusViewModel
import org.koin.mp.KoinPlatform

/*
 * Why: the JS analogue of NativeViewModels.createSyncStatus(): the first sync after a sign-in, which the app's snackbar
 * shows between messages. The phase is SyncStatusPhase's name: HIDDEN, BRINGING_DATA, ALL_SET or FAILED.
 */
class SyncStatusPresenter {
    private val holder = ViewModelHolder(SyncStatusViewModel::class) { KoinPlatform.getKoin().get() }

    fun observePhase(onChange: (String) -> Unit): JsWatch =
        holder.viewModel.stateWatcher.observeJs { state -> onChange(state.phase.name) }

    fun dispose() {
        holder.clear()
    }
}
