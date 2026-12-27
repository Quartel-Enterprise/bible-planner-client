package com.quare.bibleplanner.windows.bridge.screen.episodes

import com.quare.bibleplanner.core.prostatus.domain.usecase.ObserveIsProUser
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

// Why: who is Pro takes a request, or never comes offline, and the dialog can't wait for it for long.
internal class ObserveProEpisode(
    private val observeIsProUser: ObserveIsProUser,
) {
    private val longestWait: Duration = 2.seconds

    operator fun invoke(): Flow<ProEpisodeState> = channelFlow {
        val fallback = launch {
            delay(longestWait)
            send(false)
        }
        observeIsProUser().collect { isPro ->
            fallback.cancel()
            send(isPro)
        }
    }.distinctUntilChanged().map(::ProEpisodeState)
}
