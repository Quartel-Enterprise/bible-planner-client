package com.quare.bibleplanner.windows.bridge.screen.downloads

import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update

// Why: the app shows them outside its pages, on the taskbar and as Windows' notifications, which only it can.
internal class WindowsDownloads {
    private val progressById = MutableStateFlow(emptyMap<String, Float>())
    private val channel = Channel<DownloadsAction>(Channel.UNLIMITED)

    val state: Flow<DownloadsState> = progressById
        .map { progresses ->
            DownloadsState(
                progress = progresses.values
                    .takeIf { values -> values.isNotEmpty() }
                    ?.average()
                    ?.toFloat(),
            )
        }.distinctUntilChanged()

    val actions: Flow<DownloadsAction> = channel.receiveAsFlow()

    fun start(
        id: String,
        progress: Float,
    ) {
        progressById.update { current -> current + (id to progress) }
    }

    // Why: the last progress of a download may arrive after its end, which must not bring it back.
    fun move(
        id: String,
        progress: Float,
    ) {
        progressById.update { current -> if (id in current) current + (id to progress) else current }
    }

    fun stop(id: String) {
        progressById.update { current -> current - id }
    }

    fun tell(action: DownloadsAction) {
        channel.trySend(action)
    }
}
