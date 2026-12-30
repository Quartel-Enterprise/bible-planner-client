package com.quare.bibleplanner.core.episodes.domain.model

/*
 * Why: only a book's introduction, episode 0, is free and needs no account; a short book has no
 * episode 0, so all of it is Pro. The server applies the same rule, this one only draws the locks.
 */
val EpisodeModel.isFree: Boolean get() = isFreeEpisodeNumber(number)

fun isFreeEpisodeNumber(number: Int): Boolean = isIntroduction(number)
