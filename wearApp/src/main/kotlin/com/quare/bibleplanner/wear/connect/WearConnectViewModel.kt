package com.quare.bibleplanner.wear.connect

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.quare.bibleplanner.core.watch.presentation.connect.WatchConnectPresenter
import kotlinx.coroutines.CoroutineScope

internal class WearConnectViewModel(
    createPresenter: (CoroutineScope) -> WatchConnectPresenter,
) : ViewModel() {
    val presenter: WatchConnectPresenter = createPresenter(viewModelScope)
}
