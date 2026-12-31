package com.quare.bibleplanner.feature.episodes.domain.usecase

import kotlinx.coroutines.flow.Flow

/*
 * Why: true only while the covers are on and the person lets them move. A still cover of a series is the picture it
 * already has, so false is today's screen and nothing to download, whatever the reason.
 */
internal fun interface ObserveSeriesCoverAnimationsEnabled {
    operator fun invoke(): Flow<Boolean>
}
