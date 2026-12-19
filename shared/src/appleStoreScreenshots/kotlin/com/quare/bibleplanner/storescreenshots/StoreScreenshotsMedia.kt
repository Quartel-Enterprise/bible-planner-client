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
import com.quare.bibleplanner.core.provider.billing.domain.usecase.ObserveIsProUser
import com.quare.bibleplanner.core.utils.locale.Language
import kotlinx.cinterop.BetaInteropApi
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.usePinned
import kotlinx.coroutines.flow.flowOf
import org.koin.core.module.Module
import org.koin.dsl.module
import platform.Foundation.NSData
import platform.Foundation.create
import platform.Foundation.writeToFile
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

/*
 * Why: the episodes and the narration of the captures, which the app streams from a server only its real users reach.
 * The series are the published ones (StoreScreenshotsEpisodes), their pictures the files of
 * scripts/store-screenshots/episodes, and whatever plays is a silent file written here, so the players run for real and
 * a capture makes no sound.
 */
internal class StoreScreenshotsMedia(
    private val language: Language,
    private val picturesDirectory: String,
    directory: String,
) {
    private val silentAudioPath: String = "$directory/silence.wav"

    fun createModule(): Module {
        writeSilentAudio()
        return module {
            single<EpisodesRepository> {
                StoreScreenshotsEpisodes(
                    picturesDirectory = picturesDirectory,
                    audioPath = silentAudioPath,
                )
            }
            // Why: the sample reader has Pro, so no lock covers the series the captures show; the art says it is Pro's.
            factory<ObserveIsProUser> { ObserveIsProUser { flowOf(true) } }
            factory<FindCachedChapterStudy> {
                FindCachedChapterStudy { StoreScreenshotsChapterStudy.createStudy(language) }
            }
            single<ChapterAudioRepository> { SampleChapterAudioRepository(silentAudioPath) }
            factory<GetChapterListeningAccess> { GetChapterListeningAccess { ChapterListeningAccessModel.Open } }
            // Why: the app narrates no Spanish version, so its captures don't offer it either.
            factory<ObserveIsChapterListeningEnabled> {
                ObserveIsChapterListeningEnabled { flowOf(language != Language.SPANISH) }
            }
        }
    }

    // Why: the first verse passes before the capture is taken, so the reader shows the second one being read.
    private class SampleChapterAudioRepository(
        private val audioPath: String,
    ) : ChapterAudioRepository {
        override suspend fun loadChapterAudio(
            bibleVersionId: String,
            chapter: ChapterLocationModel,
        ): ChapterAudioResultModel = ChapterAudioResultModel.Ready(
            ChapterAudioModel(
                audioPath = audioPath,
                titleWords = emptyList(),
                verses = List(VERSES) { index ->
                    ChapterAudioVerseModel(
                        number = index + 1,
                        headingStart = null,
                        headingWords = emptyList(),
                        start = startOf(index),
                        end = startOf(index + 1),
                        words = emptyList(),
                    )
                },
                duration = startOf(VERSES),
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

        private fun startOf(index: Int): Duration = when (index) {
            0 -> Duration.ZERO
            1 -> 1.seconds
            else -> (SECOND_VERSE_SECONDS + (index - 2) * VERSE_SECONDS).seconds
        }

        private companion object {
            const val VERSES = 12
            const val SECOND_VERSE_SECONDS = 60
            const val VERSE_SECONDS = 8
        }
    }

    // Why: 8-bit mono samples at their middle value, the smallest file every Apple player takes.
    @OptIn(ExperimentalForeignApi::class, BetaInteropApi::class)
    private fun writeSilentAudio() {
        val sampleCount = SAMPLE_RATE * AUDIO_SECONDS
        val header = "RIFF".encodeToByteArray() + createLittleEndian(HEADER_SIZE - 8 + sampleCount) +
            "WAVEfmt ".encodeToByteArray() + createLittleEndian(FORMAT_SIZE) + byteArrayOf(1, 0, 1, 0) +
            createLittleEndian(SAMPLE_RATE) + createLittleEndian(SAMPLE_RATE) + byteArrayOf(1, 0, 8, 0) +
            "data".encodeToByteArray() + createLittleEndian(sampleCount)
        val bytes = header + ByteArray(sampleCount) { SILENCE }
        val isWritten = bytes.usePinned { pinned ->
            NSData
                .create(
                    bytes = pinned.addressOf(0),
                    length = bytes.size.toULong(),
                ).writeToFile(
                    path = silentAudioPath,
                    atomically = true,
                )
        }
        check(isWritten) { "Couldn't write $silentAudioPath" }
    }

    private fun createLittleEndian(value: Int): ByteArray =
        ByteArray(Int.SIZE_BYTES) { index -> (value shr (index * Byte.SIZE_BITS)).toByte() }

    private companion object {
        const val SAMPLE_RATE = 8_000
        const val AUDIO_SECONDS = 300
        const val HEADER_SIZE = 44
        const val FORMAT_SIZE = 16
        const val SILENCE: Byte = -128
    }
}
