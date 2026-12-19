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
 * Why: the published series with their real episode counts, and Genesis' episodes with their real titles and
 * lengths (bible-planner-media), the same the Play shots show (EpisodesSampleData): keep both in sync. The episode that
 * plays is the free introduction, with one of its own scenes and a line of its own script.
 */
internal class StoreScreenshotsEpisodes(
    private val picturesDirectory: String,
    private val audioPath: String,
) : EpisodesRepository {
    // Why: every book's series, in the Bible's order, so no list ends on a book whose episodes seem yet to come.
    private val episodeCounts: Map<BookId, Int> = BookId.entries
        .zip(
            listOf(16, 13, 8, 13, 10, 8, 10, 2, 12, 10, 11, 11, 9, 13, 5, 7, 5) +
                listOf(10, 151, 11, 7, 4, 22, 14, 4, 16, 7, 5, 2, 5, 1, 2, 4, 2, 2, 2, 2, 6, 2) +
                listOf(18, 12, 18, 14, 19, 10, 10, 7, 4, 7, 5, 4, 2, 2, 5, 2, 2, 1, 10, 5, 5, 2, 4, 1, 1, 1, 12),
        ).toMap()

    // Why: the short books whose series has no introduction, so it starts at episode 1.
    private val booksWithoutIntroduction = setOf(
        BookId.RUT,
        BookId.JOL,
        BookId.OBA,
        BookId.JON,
        BookId.NAM,
        BookId.HAB,
        BookId.ZEP,
        BookId.HAG,
        BookId.MAL,
        BookId.FIRST_TH,
        BookId.SECOND_TH,
        BookId.SECOND_TI,
        BookId.TIT,
        BookId.PHM,
        BookId.SECOND_PE,
        BookId.SECOND_JN,
        BookId.THIRD_JN,
        BookId.JUD,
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
        BookId.FIRST_SA to "1-samuel",
        BookId.SECOND_SA to "2-samuel",
        BookId.FIRST_KI to "1-kings",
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
        SampleEpisode(
            english = "Jacob on the Run",
            portuguese = "Jacó em fuga",
            spanish = "Jacob en fuga",
            chapters = 28..32,
            seconds = 681,
            picture = "episode_8",
        ),
        SampleEpisode(
            english = "The Name Israel",
            portuguese = "O nome Israel",
            spanish = "El nombre Israel",
            chapters = 33..36,
            seconds = 743,
            picture = "episode_9",
        ),
        SampleEpisode(
            english = "The Dreamer",
            portuguese = "O sonhador",
            spanish = "El soñador",
            chapters = 37..37,
            seconds = 648,
            picture = "episode_10",
        ),
        SampleEpisode(
            english = "Two Paths",
            portuguese = "Dois caminhos",
            spanish = "Dos caminos",
            chapters = 38..39,
            seconds = 658,
            picture = "episode_11",
        ),
        SampleEpisode(
            english = "From Prison to Palace",
            portuguese = "Da prisão ao palácio",
            spanish = "De la cárcel al palacio",
            chapters = 40..41,
            seconds = 667,
            picture = "episode_12",
        ),
        SampleEpisode(
            english = "The Brothers' Test",
            portuguese = "O teste dos irmãos",
            spanish = "La prueba de los hermanos",
            chapters = 42..44,
            seconds = 701,
            picture = "episode_13",
        ),
        SampleEpisode(
            english = "I Am Joseph",
            portuguese = "Eu sou José",
            spanish = "Yo soy José",
            chapters = 45..46,
            seconds = 663,
            picture = "episode_14",
        ),
        SampleEpisode(
            english = "God Meant It for Good",
            portuguese = "Deus o tornou em bem",
            spanish = "Dios lo encaminó a bien",
            chapters = 47..50,
            seconds = 701,
            picture = "episode_15",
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
            episodes = List(count) { index ->
                createEpisode(
                    bookId = bookId,
                    number = if (bookId in booksWithoutIntroduction) index + 1 else index,
                )
            },
            coverUrl = coverNames[bookId]?.let(::pictureUrlOf),
        )
    }

    /*
     * Why: only Genesis' episodes and the one Exodus goes on from are named on a screen; the rest are there for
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
