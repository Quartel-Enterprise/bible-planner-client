package com.quare.bibleplanner.storescreenshots

import com.quare.bibleplanner.core.chapterlistening.domain.model.ChapterAudioModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.ChapterAudioResultModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.ChapterAudioVerseModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.ChapterListeningAccessModel
import com.quare.bibleplanner.core.chapterlistening.domain.repository.ChapterAudioRepository
import com.quare.bibleplanner.core.chapterlistening.domain.usecase.GetChapterListeningAccess
import com.quare.bibleplanner.core.chapterlistening.domain.usecase.ObserveIsChapterListeningEnabled
import com.quare.bibleplanner.core.chapterstudy.domain.usecase.FindCachedChapterStudy
import com.quare.bibleplanner.core.episodes.domain.repository.EpisodesRepository
import com.quare.bibleplanner.core.model.book.ChapterLocationModel
import com.quare.bibleplanner.core.prostatus.domain.usecase.ObserveIsProUser
import com.quare.bibleplanner.core.utils.locale.Language
import kotlinx.coroutines.flow.flowOf
import org.koin.core.module.Module
import org.koin.dsl.module

/*
 * Why: the episodes and the narration of the captures and the store video, which the app streams from a server only its
 * real users reach. The series are the published ones (StoreScreenshotsEpisodes), their pictures the files of
 * picturesDirectory (prepare-pictures.mjs's on Apple, scripts/store-screenshots/episodes elsewhere), and whatever plays
 * is a silent file (createSilentAudio) the platform wrote at silentAudioPath, so the players run for real and a capture
 * makes no sound.
 */
internal class StoreScreenshotsMedia(
    private val language: Language,
    private val picturesDirectory: String,
    private val silentAudioPath: String,
    private val narrationVerses: List<ChapterAudioVerseModel>,
    private val introductionTimeline: StoreScreenshotsTimeline,
) {
    fun createModule(): Module = module {
        single<EpisodesRepository> {
            StoreScreenshotsEpisodes(
                picturesDirectory = picturesDirectory,
                audioPath = silentAudioPath,
                introductionTimeline = introductionTimeline,
            )
        }
        // Why: the sample reader has Pro, so no lock covers the series the captures show; the art says it is Pro's.
        factory<ObserveIsProUser> { ObserveIsProUser { flowOf(true) } }
        factory<FindCachedChapterStudy> {
            FindCachedChapterStudy { StoreScreenshotsChapterStudy.createStudy(language) }
        }
        single<ChapterAudioRepository> {
            SampleChapterAudioRepository(
                audioPath = silentAudioPath,
                verses = narrationVerses,
            )
        }
        factory<GetChapterListeningAccess> { GetChapterListeningAccess { ChapterListeningAccessModel.Open } }
        // Why: the app narrates no Spanish version, so its captures don't offer it either.
        factory<ObserveIsChapterListeningEnabled> {
            ObserveIsChapterListeningEnabled { flowOf(language != Language.SPANISH) }
        }
    }

    private class SampleChapterAudioRepository(
        private val audioPath: String,
        private val verses: List<ChapterAudioVerseModel>,
    ) : ChapterAudioRepository {
        override suspend fun loadChapterAudio(
            bibleVersionId: String,
            chapter: ChapterLocationModel,
            isForPlayback: Boolean,
        ): ChapterAudioResultModel = ChapterAudioResultModel.Ready(
            ChapterAudioModel(
                audioPath = audioPath,
                titleWords = emptyList(),
                verses = verses,
                duration = verses.last().end,
            ),
        )

        override suspend fun refresh(
            bibleVersionId: String,
            chapter: ChapterLocationModel,
        ) {
            // Why: the silent file never has a newer revision.
        }

        override suspend fun evict(audioPath: String) {
            // Why: every chapter plays the same silent file.
        }

        override suspend fun markPlayed(chapter: ChapterLocationModel) {
            // Why: every chapter is open in the captures, so none is spent.
        }

        override suspend fun giveBackFreeListening(chapter: ChapterLocationModel) {
            // Why: every chapter is open in the captures, so none is spent.
        }
    }
}
