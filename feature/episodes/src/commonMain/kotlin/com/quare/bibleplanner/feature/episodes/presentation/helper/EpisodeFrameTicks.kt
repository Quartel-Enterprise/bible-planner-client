package com.quare.bibleplanner.feature.episodes.presentation.helper

import com.quare.bibleplanner.core.chapterlistening.domain.episode.EpisodePlaybackController
import com.quare.bibleplanner.core.chapterlistening.domain.model.EpisodePlaybackStatusModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlin.time.Duration

// Why: only a playing episode moves, so a paused one doesn't rebuild the player's state ten times a second.
@OptIn(ExperimentalCoroutinesApi::class)
internal fun EpisodePlaybackController.observeFrameTicks(frameTick: Duration): Flow<Unit> = state
    .map { playback -> playback.session?.status == EpisodePlaybackStatusModel.PLAYING }
    .distinctUntilChanged()
    .flatMapLatest { isPlaying ->
        if (isPlaying) {
            flow {
                while (true) {
                    emit(Unit)
                    delay(frameTick)
                }
            }
        } else {
            flowOf(Unit)
        }
    }
