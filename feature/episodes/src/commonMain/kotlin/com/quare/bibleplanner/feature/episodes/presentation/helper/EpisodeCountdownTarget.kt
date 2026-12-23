package com.quare.bibleplanner.feature.episodes.presentation.helper

import com.quare.bibleplanner.core.episodes.domain.model.EpisodeModel
import com.quare.bibleplanner.core.episodes.domain.model.isLocked
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeEndingModel
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodePlayerInputModel
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodePlayerLocalStateModel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged

/*
 * Why: the episode that plays on by itself once this one ends: only a free one to play, so a locked one waits for
 * the person, as every one does with autoplay off. It follows the series and the subscription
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

// Why: only the local fields the target depends on count, so the countdown doesn't restart on every other change.
internal fun EpisodePlayerCelebration.observeCountdownTarget(
    ending: Flow<EpisodeEndingModel>,
    local: Flow<EpisodePlayerLocalStateModel>,
    input: Flow<EpisodePlayerInputModel?>,
    bookId: BookId,
): Flow<EpisodeModel?> = combine(
    ending,
    local.distinctUntilChanged { old, new ->
        old.episodeNumber == new.episodeNumber &&
            old.celebratedHereEpisodeCount == new.celebratedHereEpisodeCount &&
            old.isAutoPlayNextEnabled == new.isAutoPlayNextEnabled
    },
    input,
) { latestEnding, latestLocal, latestInput ->
    findCountdownTargetOrNull(
        ending = latestEnding,
        local = latestLocal,
        input = latestInput,
        bookId = bookId,
    )
}.distinctUntilChanged()
