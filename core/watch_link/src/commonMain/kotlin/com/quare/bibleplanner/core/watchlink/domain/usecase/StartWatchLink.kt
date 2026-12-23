package com.quare.bibleplanner.core.watchlink.domain.usecase

import com.quare.bibleplanner.core.watchlink.domain.model.WatchLinkStartResult

fun interface StartWatchLink {
    suspend operator fun invoke(): WatchLinkStartResult
}
