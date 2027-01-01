package com.quare.bibleplanner.core.sync

import com.quare.bibleplanner.core.user.domain.BackgroundSession
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow

internal class FakeBackgroundSession : BackgroundSession {
    val isSessionHeld = MutableStateFlow(true)
    var canPrepare = true

    override suspend fun prepare(): Boolean = canPrepare

    override fun isHeld(): Boolean = isSessionHeld.value

    override fun observeIsHeld(): Flow<Boolean> = isSessionHeld
}
