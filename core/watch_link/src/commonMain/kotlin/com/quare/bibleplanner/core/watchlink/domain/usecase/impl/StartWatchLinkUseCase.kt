package com.quare.bibleplanner.core.watchlink.domain.usecase.impl

import com.quare.bibleplanner.core.watchlink.domain.model.WatchLinkStartResult
import com.quare.bibleplanner.core.watchlink.domain.repository.WatchLinkRepository
import com.quare.bibleplanner.core.watchlink.domain.usecase.StartWatchLink

internal class StartWatchLinkUseCase(
    private val repository: WatchLinkRepository,
) : StartWatchLink {
    override suspend fun invoke(): WatchLinkStartResult = repository.start()
}
