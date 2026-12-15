package com.quare.bibleplanner.feature.episodes.presentation.helper

import com.quare.bibleplanner.core.episodes.domain.model.EpisodeModel
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeEndingModel
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodePlayerInputModel
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodePlayerLocalStateModel

/*
 * Why: the episode that plays on by itself once this one ends: only a free one to play, so a locked one waits for
 * the person, as every one does with "play the next one by itself" off. It follows the series and the subscription
 * too, which may load after the episode ended, and waits for the person to close the series' celebration when this
 * episode completed it.
 */
internal fun EpisodePlayerCelebration.findCountdownTargetOrNull(
    ending: EpisodeEndingModel,
    local: EpisodePlayerLocalStateModel,
    input: EpisodePlayerInputModel?,
    bookId: BookId,
): EpisodeModel? {
    val session = ending.playback.session
    val episodeNumber = local.episodeNumber
    val hasEnded = session.hasEnded(
        bookId = bookId,
        episodeNumber = episodeNumber,
    ) &&
        session?.hasEndedBySleepTimer == false
    val isHeld = isCountdownHeld(
        ending = ending,
        input = input,
        bookId = bookId,
        episodeNumber = episodeNumber,
        celebratedHereEpisodeCount = local.celebratedHereEpisodeCount,
    )
    return input
        ?.takeIf { hasEnded && !isHeld && local.isAutoPlayNextEnabled }
        ?.findNextEpisodeOrNull(episodeNumber)
        ?.takeUnless { next -> next.isLocked(input.isPro) }
}
