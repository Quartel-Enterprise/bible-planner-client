package com.quare.bibleplanner.core.chapterlistening.domain.episode

import com.quare.bibleplanner.core.chapterlistening.domain.model.EpisodePlaybackStateModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.EpisodePlaybackStatusModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.ListeningTimeModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.NowPlayingArtworkModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.NowPlayingModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.NowPlayingNavigationModel
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeImageModel
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeMediaModel
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

// Why: the system player runs at its own rate, so its time is the episode's divided by the speed, in whole seconds.
internal fun EpisodePlaybackStateModel.toNowPlayingOrNull(skipInterval: Duration): NowPlayingModel? {
    val current = session ?: return null
    val rate = speed.toDouble()
    return NowPlayingModel(
        chapterTitle = current.title,
        subtitle = current.seriesTitle,
        verseNumber = null,
        artwork = current.media?.toArtworkOrNull(),
        navigation = NowPlayingNavigationModel.Skip(skipInterval),
        time = ListeningTimeModel(
            elapsed = (current.position / rate).inWholeSeconds.seconds,
            total = current.duration / rate,
        ),
        isAudioLoaded = current.media != null && current.status != EpisodePlaybackStatusModel.PREPARING,
        isPlaying = current.isPlaying,
    )
}

// Why: the thumbnail is the episode's cover; an episode without one shows its first scene's picture instead.
private fun EpisodeMediaModel.toArtworkOrNull(): NowPlayingArtworkModel? {
    val image = thumbnail ?: timeline.scenes.firstOrNull()?.let { scene ->
        EpisodeImageModel(
            url = scene.imageUrl,
            cacheKey = scene.imageCacheKey,
        )
    } ?: return null
    return NowPlayingArtworkModel(
        url = image.url,
        cacheKey = image.cacheKey,
    )
}
