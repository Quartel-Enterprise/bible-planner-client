package com.quare.bibleplanner.wear.reader

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.quare.bibleplanner.core.watch.presentation.reader.WatchReaderPresenter
import kotlinx.coroutines.CoroutineScope

internal class WearReaderViewModel(
    createPresenter: (CoroutineScope) -> WatchReaderPresenter,
) : ViewModel() {
    val presenter: WatchReaderPresenter = createPresenter(viewModelScope)
}
