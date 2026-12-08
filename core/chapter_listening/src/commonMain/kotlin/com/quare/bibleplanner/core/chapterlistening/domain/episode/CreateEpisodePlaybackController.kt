package com.quare.bibleplanner.core.chapterlistening.domain.episode

import com.quare.bibleplanner.core.chapterlistening.domain.audio.ListeningAudioFocus
import com.quare.bibleplanner.core.chapterlistening.domain.audio.ListeningAudioOwner
import com.quare.bibleplanner.core.chapterlistening.domain.controller.ListeningSleepTimer
import com.quare.bibleplanner.core.chapterlistening.domain.repository.ChapterListeningSettingsRepository
import com.quare.bibleplanner.core.date.CurrentTimestampProvider
import com.quare.bibleplanner.core.episodes.domain.repository.EpisodeProgressRepository
import com.quare.bibleplanner.core.episodes.domain.repository.EpisodesRepository
import com.quare.bibleplanner.core.user.domain.usecase.ObserveAuthenticatedUserId
import kotlinx.coroutines.CoroutineScope

// Why: the episode controller's collaborators share one store and the listening scope, as the chapter one's do.
internal fun createEpisodePlaybackController(
    scope: CoroutineScope,
    audioFocus: ListeningAudioFocus,
    episodesRepository: EpisodesRepository,
    progressRepository: EpisodeProgressRepository,
    settingsRepository: ChapterListeningSettingsRepository,
    currentTimestampProvider: CurrentTimestampProvider,
    observeAuthenticatedUserId: ObserveAuthenticatedUserId,
): EpisodePlaybackControllerImpl {
    val store = EpisodePlaybackStateStore()
    val controller = EpisodePlaybackControllerImpl(
        scope = scope,
        store = store,
        audioPlayer = audioFocus.playerFor(ListeningAudioOwner.EPISODE),
        mediaSession = audioFocus.sessionFor(ListeningAudioOwner.EPISODE),
        episodesRepository = episodesRepository,
        progressRepository = progressRepository,
        settingsRepository = settingsRepository,
        sleepTimer = ListeningSleepTimer(
            scope = scope,
            host = store,
            // Why: the episodes' analytics come with their screens; the timer ending is tracked then.
            trackSleepTimerEnded = {},
        ),
        progressSaver = EpisodeProgressSaver(
            scope = scope,
            progressRepository = progressRepository,
            readSession = { store.session },
        ),
        currentTimestampProvider = currentTimestampProvider,
        claimAudioFocus = { audioFocus.claim(ListeningAudioOwner.EPISODE) },
        observeAuthenticatedUserId = observeAuthenticatedUserId,
    )
    audioFocus.register(
        owner = ListeningAudioOwner.EPISODE,
        client = controller::onAudioFocusLost,
    )
    return controller
}
