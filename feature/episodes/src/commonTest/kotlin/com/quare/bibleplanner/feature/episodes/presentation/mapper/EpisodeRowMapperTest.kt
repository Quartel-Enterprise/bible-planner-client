package com.quare.bibleplanner.feature.episodes.presentation.mapper

import com.quare.bibleplanner.core.chapterlistening.domain.model.EpisodePlaybackSessionModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.EpisodePlaybackStatusModel
import com.quare.bibleplanner.core.chapterlistening.testing.session
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeDownloadKeyModel
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeDownloadModel
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeDownloadsModel
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeProgressModel
import com.quare.bibleplanner.core.episodes.domain.resolver.EpisodeLanguagePicker
import com.quare.bibleplanner.core.episodes.testing.episode
import com.quare.bibleplanner.core.episodes.testing.illustratedEpisode
import com.quare.bibleplanner.core.episodes.testing.languageDetails
import com.quare.bibleplanner.core.episodes.testing.progress
import com.quare.bibleplanner.core.episodes.testing.thumbnailUrl
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.utils.locale.Language
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeRowContextModel
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeRowDownload
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeRowPlayback
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeRowUiModel
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

internal class EpisodeRowMapperTest {
    private val mapper = EpisodeRowMapper(EpisodeLanguagePicker())

    @Test
    fun `GIVEN an episode WHEN mapping THEN shows its number title chapters and duration rounded up`() {
        // Given
        val episode = episode(
            number = 3,
            chapters = 2..5,
            languages = mapOf(
                Language.ENGLISH to languageDetails(
                    title = "The flood",
                    durationSeconds = 61,
                ),
            ),
        )

        // When
        val row = mapper.toRow(
            episode = episode,
            context = createContext(),
        )

        // Then
        assertEquals(
            EpisodeRowUiModel(
                number = 3,
                title = "The flood",
                thumbnailUrl = null,
                firstChapter = 2,
                lastChapter = 5,
                durationMinutes = 2,
                progressPercent = 0,
                isFinished = false,
                isLocked = true,
                playback = EpisodeRowPlayback.NONE,
                download = EpisodeRowDownload.Hidden,
            ),
            row,
        )
    }

    @Test
    fun `GIVEN an episode of whole minutes WHEN mapping THEN does not round the duration up`() {
        // Given
        val episode = episode(
            number = 1,
            languages = mapOf(
                Language.ENGLISH to languageDetails(
                    title = "Creation",
                    durationSeconds = 120,
                ),
            ),
        )

        // When
        val row = mapper.toRow(
            episode = episode,
            context = createContext(),
        )

        // Then
        assertEquals(2, row.durationMinutes)
    }

    @Test
    fun `GIVEN an episode in the app language WHEN mapping THEN titles it in the app language`() {
        // Given
        val episode = episode(1)

        // When
        val row = mapper.toRow(
            episode = episode,
            context = createContext(appLanguage = Language.PORTUGUESE_BRAZIL),
        )

        // Then
        assertEquals("Episodio 1", row.title)
        assertEquals(20, row.durationMinutes)
    }

    @Test
    fun `GIVEN an episode in the app language WHEN mapping THEN shows its thumbnail in the app language`() {
        // Given
        val episode = illustratedEpisode(1)

        // When
        val row = mapper.toRow(
            episode = episode,
            context = createContext(appLanguage = Language.PORTUGUESE_BRAZIL),
        )

        // Then
        assertEquals(
            thumbnailUrl(
                episode = 1,
                language = Language.PORTUGUESE_BRAZIL,
            ),
            row.thumbnailUrl,
        )
    }

    @Test
    fun `GIVEN an episode not in the app language WHEN mapping THEN shows its English thumbnail`() {
        // Given
        val episode = illustratedEpisode(1)

        // When
        val row = mapper.toRow(
            episode = episode,
            context = createContext(appLanguage = Language.SPANISH),
        )

        // Then
        assertEquals(
            thumbnailUrl(
                episode = 1,
                language = Language.ENGLISH,
            ),
            row.thumbnailUrl,
        )
    }

    @Test
    fun `GIVEN no thumbnail in the language of the row WHEN mapping THEN shows no thumbnail`() {
        // Given
        val episode = episode(
            number = 1,
            languages = mapOf(
                Language.ENGLISH to languageDetails(
                    title = "Episode 1",
                    durationSeconds = 600,
                    thumbnailUrl = thumbnailUrl(
                        episode = 1,
                        language = Language.ENGLISH,
                    ),
                ),
                Language.PORTUGUESE_BRAZIL to languageDetails(
                    title = "Episodio 1",
                    durationSeconds = 1200,
                ),
            ),
        )

        // When
        val row = mapper.toRow(
            episode = episode,
            context = createContext(appLanguage = Language.PORTUGUESE_BRAZIL),
        )

        // Then
        assertNull(row.thumbnailUrl)
    }

    @Test
    fun `GIVEN an episode that covers no chapter WHEN mapping THEN has no first and last chapter`() {
        // Given
        val episode = episode(
            number = 0,
            chapters = null,
        )

        // When
        val row = mapper.toRow(
            episode = episode,
            context = createContext(),
        )

        // Then
        assertEquals(null, row.firstChapter)
        assertEquals(null, row.lastChapter)
    }

    @Test
    fun `GIVEN an episode with no language WHEN mapping THEN has an empty title and no duration`() {
        // Given
        val episode = episode(
            number = 1,
            languages = emptyMap(),
        )

        // When
        val row = mapper.toRow(
            episode = episode,
            context = createContext(),
        )

        // Then
        assertEquals("", row.title)
        assertEquals(0, row.durationMinutes)
        assertEquals(0, row.progressPercent)
    }

    @Test
    fun `GIVEN an episode finished in another language WHEN mapping THEN shows it finished at full progress`() {
        // Given
        val savedProgress = listOf(
            progress(
                episode = 1,
                language = Language.PORTUGUESE_BRAZIL,
                isFinished = true,
            ),
        )

        // When
        val row = mapper.toRow(
            episode = episode(1),
            context = createContext(progress = savedProgress),
        )

        // Then
        assertTrue(row.isFinished)
        assertEquals(100, row.progressPercent)
    }

    @Test
    fun `GIVEN progress in the picked language and a later one in another WHEN mapping THEN uses the picked one`() {
        // Given
        val savedProgress = listOf(
            progress(
                episode = 1,
                language = Language.ENGLISH,
                positionSeconds = 150.0,
                updatedAtEpochMillis = 10,
            ),
            progress(
                episode = 1,
                language = Language.PORTUGUESE_BRAZIL,
                positionSeconds = 1100.0,
                updatedAtEpochMillis = 90,
            ),
        )

        // When
        val row = mapper.toRow(
            episode = episode(1),
            context = createContext(progress = savedProgress),
        )

        // Then
        assertEquals(25, row.progressPercent)
        assertFalse(row.isFinished)
    }

    @Test
    fun `GIVEN progress only in other languages WHEN mapping THEN uses the latest with the duration of its language`() {
        // Given
        val savedProgress = listOf(
            progress(
                episode = 1,
                language = Language.SPANISH,
                positionSeconds = 30.0,
                updatedAtEpochMillis = 10,
            ),
            progress(
                episode = 1,
                language = Language.PORTUGUESE_BRAZIL,
                positionSeconds = 600.0,
                updatedAtEpochMillis = 90,
            ),
            progress(
                episode = 2,
                language = Language.ENGLISH,
                positionSeconds = 500.0,
                updatedAtEpochMillis = 99,
            ),
        )

        // When
        val row = mapper.toRow(
            episode = episode(1),
            context = createContext(progress = savedProgress),
        )

        // Then
        assertEquals(50, row.progressPercent)
    }

    @Test
    fun `GIVEN a position that is not a whole percent WHEN mapping THEN rounds the progress down`() {
        // Given
        val savedProgress = listOf(
            progress(
                episode = 1,
                positionSeconds = 305.9,
            ),
        )

        // When
        val row = mapper.toRow(
            episode = episode(1),
            context = createContext(progress = savedProgress),
        )

        // Then
        assertEquals(50, row.progressPercent)
    }

    @Test
    fun `GIVEN an unfinished position at or past the end WHEN mapping THEN shows it not started`() {
        // Given
        val savedProgress = listOf(
            progress(
                episode = 1,
                positionSeconds = 900.0,
            ),
        )

        // When
        val row = mapper.toRow(
            episode = episode(1),
            context = createContext(progress = savedProgress),
        )

        // Then
        assertEquals(0, row.progressPercent)
        assertFalse(row.isFinished)
    }

    @Test
    fun `GIVEN a negative position WHEN mapping THEN floors the progress at zero`() {
        // Given
        val savedProgress = listOf(
            progress(
                episode = 1,
                positionSeconds = -10.0,
            ),
        )

        // When
        val row = mapper.toRow(
            episode = episode(1),
            context = createContext(progress = savedProgress),
        )

        // Then
        assertEquals(0, row.progressPercent)
    }

    @Test
    fun `GIVEN progress in a language the episode no longer has WHEN mapping THEN shows no progress`() {
        // Given
        val savedProgress = listOf(
            progress(
                episode = 1,
                language = Language.SPANISH,
                positionSeconds = 300.0,
            ),
        )

        // When
        val row = mapper.toRow(
            episode = episode(1),
            context = createContext(progress = savedProgress),
        )

        // Then
        assertEquals(0, row.progressPercent)
    }

    @Test
    fun `GIVEN an episode with a zero duration WHEN mapping THEN shows no progress`() {
        // Given
        val episode = episode(
            number = 1,
            languages = mapOf(
                Language.ENGLISH to languageDetails(
                    title = "Empty",
                    durationSeconds = 0,
                ),
            ),
        )

        // When
        val row = mapper.toRow(
            episode = episode,
            context = createContext(
                progress = listOf(
                    progress(
                        episode = 1,
                        positionSeconds = 10.0,
                    ),
                ),
            ),
        )

        // Then
        assertEquals(0, row.progressPercent)
    }

    @Test
    fun `GIVEN a Pro user WHEN mapping a Pro episode THEN it is unlocked`() {
        // Given
        val context = createContext(isPro = true)

        // When
        val row = mapper.toRow(
            episode = episode(4),
            context = context,
        )

        // Then
        assertFalse(row.isLocked)
    }

    @Test
    fun `GIVEN a free user WHEN mapping the introduction THEN it is unlocked`() {
        // Given
        val context = createContext(isPro = false)

        // When
        val row = mapper.toRow(
            episode = episode(0),
            context = context,
        )

        // Then
        assertFalse(row.isLocked)
    }

    @Test
    fun `GIVEN each status of the session of the episode WHEN mapping THEN shows the matching playback`() {
        // Given
        val expected = mapOf(
            EpisodePlaybackStatusModel.PREPARING to EpisodeRowPlayback.LOADING,
            EpisodePlaybackStatusModel.PLAYING to EpisodeRowPlayback.PLAYING,
            EpisodePlaybackStatusModel.PAUSED to EpisodeRowPlayback.PAUSED,
            EpisodePlaybackStatusModel.INTERRUPTED to EpisodeRowPlayback.PAUSED,
            EpisodePlaybackStatusModel.FINISHED to EpisodeRowPlayback.NONE,
            EpisodePlaybackStatusModel.UNAVAILABLE to EpisodeRowPlayback.NONE,
        )

        // When
        val playbacks = expected.keys.associateWith { status ->
            mapper
                .toRow(
                    episode = episode(1),
                    context = createContext(
                        session = session(
                            bookId = BookId.GEN,
                            episode = 1,
                            status = status,
                        ),
                    ),
                ).playback
        }

        // Then
        assertEquals(expected, playbacks)
    }

    @Test
    fun `GIVEN another episode of the book playing WHEN mapping THEN shows no playback`() {
        // Given
        val context = createContext(
            session = session(
                bookId = BookId.GEN,
                episode = 2,
                status = EpisodePlaybackStatusModel.PLAYING,
            ),
        )

        // When
        val row = mapper.toRow(
            episode = episode(1),
            context = context,
        )

        // Then
        assertEquals(EpisodeRowPlayback.NONE, row.playback)
    }

    @Test
    fun `GIVEN the same episode number of another book playing WHEN mapping THEN shows no playback`() {
        // Given
        val context = createContext(
            session = session(
                bookId = BookId.EXO,
                episode = 1,
                status = EpisodePlaybackStatusModel.PLAYING,
            ),
        )

        // When
        val row = mapper.toRow(
            episode = episode(1),
            context = context,
        )

        // Then
        assertEquals(EpisodeRowPlayback.NONE, row.playback)
    }

    @Test
    fun `GIVEN a platform without downloads WHEN mapping a downloaded episode THEN hides the download`() {
        // Given
        val downloads = EpisodeDownloadsModel(
            isSupported = false,
            downloads = listOf(createDownload(englishKey(1))),
            progressByKey = emptyMap(),
        )

        // When
        val row = mapper.toRow(
            episode = episode(1),
            context = createContext(downloads = downloads),
        )

        // Then
        assertEquals(EpisodeRowDownload.Hidden, row.download)
    }

    @Test
    fun `GIVEN an episode with no language WHEN mapping with downloads supported THEN hides the download`() {
        // Given
        val episode = episode(
            number = 1,
            languages = emptyMap(),
        )

        // When
        val row = mapper.toRow(
            episode = episode,
            context = createContext(downloads = createSupportedDownloads()),
        )

        // Then
        assertEquals(EpisodeRowDownload.Hidden, row.download)
    }

    @Test
    fun `GIVEN a locked episode not downloaded WHEN mapping THEN offers the download`() {
        // Given
        val context = createContext(
            isPro = false,
            downloads = createSupportedDownloads(),
        )

        // When
        val row = mapper.toRow(
            episode = episode(4),
            context = context,
        )

        // Then
        assertTrue(row.isLocked)
        assertEquals(EpisodeRowDownload.NotDownloaded, row.download)
    }

    @Test
    fun `GIVEN a download of the episode under way WHEN mapping THEN shows its progress as a percent`() {
        // Given
        val downloads = createSupportedDownloads(progress = mapOf(englishKey(1) to 0.426f))

        // When
        val row = mapper.toRow(
            episode = episode(1),
            context = createContext(downloads = downloads),
        )

        // Then
        assertEquals(EpisodeRowDownload.Downloading(42), row.download)
    }

    @Test
    fun `GIVEN a download progress past the end WHEN mapping THEN caps the percent at full`() {
        // Given
        val downloads = createSupportedDownloads(progress = mapOf(englishKey(1) to 1.5f))

        // When
        val row = mapper.toRow(
            episode = episode(1),
            context = createContext(downloads = downloads),
        )

        // Then
        assertEquals(EpisodeRowDownload.Downloading(100), row.download)
    }

    @Test
    fun `GIVEN a negative download progress WHEN mapping THEN floors the percent at zero`() {
        // Given
        val downloads = createSupportedDownloads(progress = mapOf(englishKey(1) to -0.2f))

        // When
        val row = mapper.toRow(
            episode = episode(1),
            context = createContext(downloads = downloads),
        )

        // Then
        assertEquals(EpisodeRowDownload.Downloading(0), row.download)
    }

    @Test
    fun `GIVEN the episode downloaded in the language of the row WHEN mapping THEN shows it downloaded`() {
        // Given
        val portugueseKey = EpisodeDownloadKeyModel(
            bookId = BookId.GEN,
            episode = 1,
            language = Language.PORTUGUESE_BRAZIL,
        )

        // When
        val row = mapper.toRow(
            episode = episode(1),
            context = createContext(
                appLanguage = Language.PORTUGUESE_BRAZIL,
                downloads = createSupportedDownloads(downloads = listOf(createDownload(portugueseKey))),
            ),
        )

        // Then
        assertEquals(EpisodeRowDownload.Downloaded, row.download)
    }

    @Test
    fun `GIVEN the episode downloaded only in another language WHEN mapping THEN shows it not downloaded`() {
        // Given
        val downloads = createSupportedDownloads(downloads = listOf(createDownload(englishKey(1))))

        // When
        val row = mapper.toRow(
            episode = episode(1),
            context = createContext(
                appLanguage = Language.PORTUGUESE_BRAZIL,
                downloads = downloads,
            ),
        )

        // Then
        assertEquals(EpisodeRowDownload.NotDownloaded, row.download)
    }

    @Test
    fun `GIVEN an episode not in the app language downloaded in English WHEN mapping THEN shows it downloaded`() {
        // Given
        val downloads = createSupportedDownloads(downloads = listOf(createDownload(englishKey(1))))

        // When
        val row = mapper.toRow(
            episode = episode(1),
            context = createContext(
                appLanguage = Language.SPANISH,
                downloads = downloads,
            ),
        )

        // Then
        assertEquals(EpisodeRowDownload.Downloaded, row.download)
    }

    @Test
    fun `GIVEN the same episode number downloaded for another book WHEN mapping THEN shows it not downloaded`() {
        // Given
        val exodusKey = EpisodeDownloadKeyModel(
            bookId = BookId.EXO,
            episode = 1,
            language = Language.ENGLISH,
        )
        val downloads = createSupportedDownloads(
            downloads = listOf(createDownload(exodusKey)),
            progress = mapOf(exodusKey to 0.5f),
        )

        // When
        val row = mapper.toRow(
            episode = episode(1),
            context = createContext(downloads = downloads),
        )

        // Then
        assertEquals(EpisodeRowDownload.NotDownloaded, row.download)
    }

    private fun englishKey(episode: Int): EpisodeDownloadKeyModel = EpisodeDownloadKeyModel(
        bookId = BookId.GEN,
        episode = episode,
        language = Language.ENGLISH,
    )

    private fun createDownload(key: EpisodeDownloadKeyModel): EpisodeDownloadModel = EpisodeDownloadModel(
        key = key,
        version = 1,
        sizeBytes = 1_000,
        downloadedAtEpochMillis = 0,
    )

    private fun createSupportedDownloads(
        downloads: List<EpisodeDownloadModel> = emptyList(),
        progress: Map<EpisodeDownloadKeyModel, Float> = emptyMap(),
    ): EpisodeDownloadsModel = EpisodeDownloadsModel(
        isSupported = true,
        downloads = downloads,
        progressByKey = progress,
    )

    private fun createContext(
        progress: List<EpisodeProgressModel> = emptyList(),
        appLanguage: Language = Language.ENGLISH,
        isPro: Boolean = false,
        session: EpisodePlaybackSessionModel? = null,
        downloads: EpisodeDownloadsModel = EpisodeDownloadsModel(
            isSupported = false,
            downloads = emptyList(),
            progressByKey = emptyMap(),
        ),
    ): EpisodeRowContextModel = EpisodeRowContextModel(
        bookId = BookId.GEN,
        progress = progress,
        appLanguage = appLanguage,
        isPro = isPro,
        session = session,
        downloads = downloads,
    )
}
