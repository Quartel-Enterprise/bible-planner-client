package com.quare.bibleplanner.storescreenshots

import com.quare.bibleplanner.core.episodes.domain.model.EpisodeCatalogResultModel
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeLanguageDetailsModel
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeMediaModel
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeMediaResultModel
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeModel
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeSeriesModel
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeSeriesResultModel
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeTimelineModel
import com.quare.bibleplanner.core.episodes.domain.model.SceneMotionModel
import com.quare.bibleplanner.core.episodes.domain.model.TimelineCueModel
import com.quare.bibleplanner.core.episodes.domain.model.TimelineSceneModel
import com.quare.bibleplanner.core.episodes.domain.repository.EpisodesRepository
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.utils.locale.Language

/*
 * Why: the first published series with their real episode counts, and Genesis' first episodes with their real titles and
 * lengths (bible-planner-media), the same the Play shots show (EpisodesSampleData): keep both in sync. The episode that
 * plays is the free introduction, with one of its own scenes and a line of its own script.
 */
internal class StoreScreenshotsEpisodes(
    private val picturesDirectory: String,
    private val audioPath: String,
) : EpisodesRepository {
    private val episodeCounts = mapOf(
        BookId.GEN to 16,
        BookId.EXO to 13,
        BookId.LEV to 8,
        BookId.NUM to 13,
        BookId.DEU to 10,
        BookId.JOS to 8,
        BookId.JDG to 10,
        BookId.RUT to 2,
    )
    private val coverNames = mapOf(
        BookId.GEN to "genesis",
        BookId.EXO to "exodus",
        BookId.LEV to "leviticus",
        BookId.NUM to "numbers",
        BookId.DEU to "deuteronomy",
        BookId.JOS to "joshua",
        BookId.JDG to "judges",
        BookId.RUT to "ruth",
    )
    private val genesisEpisodes = listOf(
        SampleEpisode(
            english = "Before We Begin",
            portuguese = "Antes de começar",
            spanish = "Antes de empezar",
            chapters = null,
            seconds = INTRODUCTION_SECONDS,
            picture = "episode_0",
        ),
        SampleEpisode(
            english = "In the Beginning",
            portuguese = "No princípio",
            spanish = "En el principio",
            chapters = 1..2,
            seconds = 751,
            picture = "episode_1",
        ),
        SampleEpisode(
            english = "The Fall",
            portuguese = "A queda",
            spanish = "La caída",
            chapters = 3..5,
            seconds = 861,
            picture = "episode_2",
        ),
        SampleEpisode(
            english = "The Flood",
            portuguese = "O dilúvio",
            spanish = "El diluvio",
            chapters = 6..9,
            seconds = 865,
            picture = "episode_3",
        ),
        SampleEpisode(
            english = "Babel and the Nations",
            portuguese = "Babel e as nações",
            spanish = "Babel y las naciones",
            chapters = 10..11,
            seconds = 796,
            picture = "episode_4",
        ),
        SampleEpisode(
            english = "Leave Your Country",
            portuguese = "Sai da tua terra",
            spanish = "Vete de tu tierra",
            chapters = 12..17,
            seconds = 771,
            picture = "episode_5",
        ),
        SampleEpisode(
            english = "The Son of the Promise",
            portuguese = "O filho da promessa",
            spanish = "El hijo de la promesa",
            chapters = 18..23,
            seconds = 852,
            picture = "episode_6",
        ),
        SampleEpisode(
            english = "The Contested Blessing",
            portuguese = "A bênção disputada",
            spanish = "La bendición disputada",
            chapters = 24..27,
            seconds = 833,
            picture = "episode_7",
        ),
    )
    private val nextExodusEpisode = SampleEpisode(
        english = "The Book of the Covenant",
        portuguese = "O livro da aliança",
        spanish = "El libro del pacto",
        chapters = 21..24,
        seconds = 693,
        picture = "exodus",
    )

    override suspend fun fetchCatalog(): EpisodeCatalogResultModel = EpisodeCatalogResultModel.Success(
        series = episodeCounts.keys.map(::createSeries),
    )

    override suspend fun fetchSeries(bookId: BookId): EpisodeSeriesResultModel = if (bookId in episodeCounts) {
        EpisodeSeriesResultModel.Success(createSeries(bookId))
    } else {
        EpisodeSeriesResultModel.NotPublished
    }

    override suspend fun fetchEpisodeMedia(
        bookId: BookId,
        episode: Int,
        language: Language,
    ): EpisodeMediaResultModel = EpisodeMediaResultModel.Success(
        EpisodeMediaModel(
            timeline = EpisodeTimelineModel(
                title = genesisEpisodes.first().titleOf(language),
                speakers = emptyMap(),
                lines = emptyList(),
                cues = listOf(
                    TimelineCueModel(
                        startSeconds = 0.0,
                        endSeconds = INTRODUCTION_SECONDS.toDouble(),
                        text = subtitleOf(language),
                        speakerId = null,
                    ),
                ),
                scenes = listOf(
                    TimelineSceneModel(
                        imageUrl = pictureUrlOf("origins"),
                        imageCacheKey = "origins",
                        motion = SceneMotionModel.ZOOM_IN,
                        fromSeconds = 0.0,
                        toSeconds = INTRODUCTION_SECONDS.toDouble(),
                    ),
                ),
                elements = emptyList(),
                parts = emptyList(),
            ),
            audioUrl = "file://$audioPath",
            audioFilePath = audioPath,
            subtitlesUrl = null,
            thumbnail = null,
            expiresAtEpochMillis = Long.MAX_VALUE,
        ),
    )

    override suspend fun discardDownloadedMedia(
        bookId: BookId,
        episode: Int,
        language: Language,
    ) {
        // Why: nothing is downloaded here.
    }

    private fun createSeries(bookId: BookId): EpisodeSeriesModel {
        val count = episodeCounts.getValue(bookId)
        return EpisodeSeriesModel(
            bookId = bookId,
            episodeCount = count,
            parts = emptyList(),
            // Why: a short book has no introduction, so its first episode is number 1.
            episodes = List(count) { index ->
                createEpisode(
                    bookId = bookId,
                    number = if (bookId == BookId.RUT) index + 1 else index,
                )
            },
            coverUrl = pictureUrlOf(coverNames.getValue(bookId)),
        )
    }

    /*
     * Why: only Genesis' first episodes and the one Exodus goes on from are named on a screen; the rest are there for
     * their series' count.
     */
    private fun createEpisode(
        bookId: BookId,
        number: Int,
    ): EpisodeModel {
        val named = when (bookId) {
            BookId.GEN -> genesisEpisodes.getOrNull(number)
            BookId.EXO -> nextExodusEpisode.takeIf { number == NEXT_EXODUS_NUMBER }
            else -> null
        }
        return EpisodeModel(
            number = number,
            chapters = named?.chapters,
            version = 1,
            languages = Language.entries.associateWith { language ->
                EpisodeLanguageDetailsModel(
                    title = named?.titleOf(language) ?: "$number",
                    durationSeconds = named?.seconds ?: DEFAULT_SECONDS,
                    // Why: a scene with no words on it, since an episode's own thumbnail carries its title.
                    thumbnailUrl = named?.let { episode -> pictureUrlOf(episode.picture) },
                )
            },
        )
    }

    private fun pictureUrlOf(name: String): String = "file://$picturesDirectory/$name.webp"

    private fun subtitleOf(language: Language): String = when (language) {
        Language.ENGLISH -> "It's the story of all humanity."
        Language.PORTUGUESE_BRAZIL -> "É a história da humanidade inteira."
        Language.SPANISH -> "Es la historia de toda la humanidad."
    }

    private class SampleEpisode(
        private val english: String,
        private val portuguese: String,
        private val spanish: String,
        val chapters: IntRange?,
        val seconds: Int,
        val picture: String,
    ) {
        fun titleOf(language: Language): String = when (language) {
            Language.ENGLISH -> english
            Language.PORTUGUESE_BRAZIL -> portuguese
            Language.SPANISH -> spanish
        }
    }

    private companion object {
        const val INTRODUCTION_SECONDS = 225
        const val DEFAULT_SECONDS = 800
        const val NEXT_EXODUS_NUMBER = 9
    }
}
