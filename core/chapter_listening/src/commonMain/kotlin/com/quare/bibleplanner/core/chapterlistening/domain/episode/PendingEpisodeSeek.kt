package com.quare.bibleplanner.core.chapterlistening.domain.episode

import kotlin.time.Duration

// Why: a player may report the place it left for a read or two after a seek, so both ends are kept until it moves.
internal data class PendingEpisodeSeek(
    val origin: Duration,
    val target: Duration,
)
