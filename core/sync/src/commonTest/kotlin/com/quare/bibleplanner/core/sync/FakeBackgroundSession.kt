package com.quare.bibleplanner.core.sync

import com.quare.bibleplanner.core.user.domain.BackgroundSession
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow

internal class FakeBackgroundSession : BackgroundSession {
    val isSessionHeld = MutableStateFlow(true)
    var canPrepare = true

    // A drop and a reload in a row: who asks in between sees it, and who observes the session never does.
    var hasUnobservedDrop = false

    override suspend fun prepare(): Boolean = canPrepare

    override fun isHeld(): Boolean {
        val isDropped = hasUnobservedDrop
        hasUnobservedDrop = false
        return isSessionHeld.value && !isDropped
    }

    override fun observeIsHeld(): Flow<Boolean> = isSessionHeld
}
