package com.quare.bibleplanner.windows.bridge.screen

import kotlinx.serialization.json.JsonElement

// Why: what React's presenters are to TypeScript: the only way the Windows app reaches a ViewModel.
internal interface BridgeScreen {
    fun observeState(
        onChange: (JsonElement) -> Unit,
        onError: (Throwable) -> Unit,
    )

    fun observeActions(onAction: (JsonElement) -> Unit)

    fun send(event: JsonElement)

    fun close()
}
