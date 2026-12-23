package com.quare.bibleplanner.core.episodes.domain.model

fun EpisodeModel.isLocked(isPro: Boolean): Boolean = !isFree && !isPro
