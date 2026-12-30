package com.quare.bibleplanner.windows.bridge.store

import kotlinx.coroutines.CompletableDeferred

internal class PendingStoreRequest(
    val answer: CompletableDeferred<StoreAnswer>,
    val onDelivered: () -> Unit,
)
