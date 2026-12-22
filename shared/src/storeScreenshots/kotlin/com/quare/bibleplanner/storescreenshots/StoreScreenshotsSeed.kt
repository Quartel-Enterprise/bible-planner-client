package com.quare.bibleplanner.storescreenshots

import com.quare.bibleplanner.core.books.domain.usecase.InitializeBibleVersionsUseCase
import com.quare.bibleplanner.core.books.domain.usecase.InitializeBooksIfNeededUseCase
import com.quare.bibleplanner.core.books.domain.usecase.SetSelectedVersion
import com.quare.bibleplanner.core.daystudy.domain.model.DayStudyGenerationEventModel
import com.quare.bibleplanner.core.daystudy.domain.usecase.GetDayPassagesForDayStudyUseCase
import com.quare.bibleplanner.core.daystudy.domain.usecase.GetDayStudyUseCase
import com.quare.bibleplanner.core.episodes.domain.usecase.MarkEpisodeListened
import com.quare.bibleplanner.core.mobileapp.domain.usecase.DismissMobileAppCallout
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.model.book.ChapterRef
import com.quare.bibleplanner.core.model.plan.ReadingPlanType
import com.quare.bibleplanner.core.model.theme.Theme
import com.quare.bibleplanner.core.plan.domain.repository.PlanRepository
import com.quare.bibleplanner.core.plan.domain.usecase.SetPlanStartTimeUseCase
import com.quare.bibleplanner.core.plan.domain.usecase.UpdateDayNotesUseCase
import com.quare.bibleplanner.core.plan.domain.usecase.UpdateDayReadStatusUseCase
import com.quare.bibleplanner.core.preferences.themeselection.domain.usecase.SetThemeOption
import com.quare.bibleplanner.core.utils.locale.Language
import com.quare.bibleplanner.core.verseannotations.domain.model.HighlightColor
import com.quare.bibleplanner.core.verseannotations.domain.model.NoteDrawingEdit
import com.quare.bibleplanner.core.verseannotations.domain.model.PresetHighlightColor
import com.quare.bibleplanner.core.verseannotations.domain.model.VerseRef
import com.quare.bibleplanner.core.verseannotations.domain.usecase.ApplyHighlightColor
import com.quare.bibleplanner.core.verseannotations.domain.usecase.SaveVerseNote
import com.quare.bibleplanner.feature.applanguage.domain.usecase.SetAppLanguage
import com.quare.bibleplanner.feature.bibleversion.domain.DownloadBibleUseCase
import kotlinx.coroutines.flow.filterIsInstance
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import org.koin.core.Koin
import kotlin.time.Duration.Companion.days

/*
 * Why: the reading the Play plan shot shows (StoreScreenshotsReader.WEEKS_IN): the first 15 weeks and three days of the
 * 16th read, today the 16th week's fourth day. Each day was read on the date after its own, the last one today, so the dates read run on without
 * a gap and the streak message counts the same days as the streak beside it. The language's Bible version is selected, and what the screen shows of Genesis 1-3
 * comes from the fake server (StoreScreenshotsServer) through the app's own code: the reader's verses downloaded, the
 * study generated once, so it is cached and opens by itself. The chat's thread is stored (StoreScreenshotsChat).
 */
internal class StoreScreenshotsSeed(
    private val koin: Koin,
    private val clock: StoreScreenshotsClock,
    private val reader: StoreScreenshotsReader,
) {
    private val sampleHighlights = mapOf(
        PresetHighlightColor.YELLOW to listOf(1),
        PresetHighlightColor.GREEN to listOf(3, 4),
        PresetHighlightColor.TEAL to listOf(6),
    )

    // Why: the Play shot's series, one finished, one well on its way and one begun (EpisodesSampleData).
    private val sampleListenedEpisodes = when (reader) {
        StoreScreenshotsReader.WEEKS_IN -> mapOf(
            BookId.GEN to 16,
            BookId.EXO to 9,
            BookId.LEV to 2,
        )

        StoreScreenshotsReader.FIRST_DAY -> emptyMap()
    }

    suspend fun seed(run: StoreScreenshotsRun) {
        seedReading(run)
        seedScreen(run)
    }

    // Why: what every screen stands on: the language, the theme and the plan with its days read.
    suspend fun seedReading(run: StoreScreenshotsRun) {
        val language = getSampleLanguage(run.languageTag)
        val versionId = StoreScreenshotsBible.versionIdOf(language)
        koin.get<InitializeBooksIfNeededUseCase>()()
        koin.get<InitializeBibleVersionsUseCase>()()
        koin.get<SetAppLanguage>()(language)
        koin.get<SetSelectedVersion>()(versionId)
        koin.get<SetThemeOption>()(if (run.isDark) Theme.DARK else Theme.LIGHT)
        koin.get<PlanRepository>().setSelectedReadingPlan(ReadingPlanType.BOOKS)
        // Why: the Mac's and the web's shots show the app, not the sidebar's invitation to get the phone app.
        koin.get<DismissMobileAppCallout>()()
        val today = clock.getDeviceTimestamp()
        val planStart = today - reader.readDays.days.inWholeMilliseconds
        koin.get<SetPlanStartTimeUseCase>()(SetPlanStartTimeUseCase.Strategy.SpecificTime(planStart))
        markSampleDaysRead(planStart)
        koin.get<UpdateDayNotesUseCase>()(
            weekNumber = SAMPLE_WEEK,
            dayNumber = SAMPLE_DAY,
            readingPlanType = ReadingPlanType.BOOKS,
            notes = getSampleNote(language),
        )
    }

    suspend fun seedScreen(run: StoreScreenshotsRun) {
        val language = getSampleLanguage(run.languageTag)
        val versionId = StoreScreenshotsBible.versionIdOf(language)
        when (run.screen) {
            // Why: the Apple seed starts the narration itself, once the reader is open (StoreScreenshots).
            StoreScreenshotsScreen.READ, StoreScreenshotsScreen.LISTENING -> downloadBible(versionId)

            StoreScreenshotsScreen.ANNOTATIONS -> {
                downloadBible(versionId)
                annotateSampleChapter(
                    versionId = versionId,
                    language = language,
                )
            }

            StoreScreenshotsScreen.EPISODES -> markSampleEpisodesListened(language)

            StoreScreenshotsScreen.STUDY -> generateSampleStudy()

            // Why: the chat suggests the study's questions, as after the study's own "ask" button.
            StoreScreenshotsScreen.CHAT -> {
                generateSampleStudy()
                StoreScreenshotsChat(koin.get()).seed(
                    language = language,
                    reader = reader,
                    now = clock.getDeviceTimestamp(),
                )
            }

            StoreScreenshotsScreen.PLAN,
            StoreScreenshotsScreen.BOOKS,
            StoreScreenshotsScreen.DAY,
            StoreScreenshotsScreen.EPISODE_PLAYER,
            -> Unit
        }
    }

    private suspend fun downloadBible(versionId: String) {
        koin.get<DownloadBibleUseCase>()(versionId).getOrThrow()
    }

    // Why: the Play shot's highlights, in the colors every reader has, and its note (ReadSampleData).
    private suspend fun annotateSampleChapter(
        versionId: String,
        language: Language,
    ) {
        val chapter = ChapterRef(
            bibleVersionId = versionId,
            bookId = BookId.GEN,
            chapterNumber = 1,
        )
        val applyHighlightColor = koin.get<ApplyHighlightColor>()
        sampleHighlights.forEach { (color, verseNumbers) ->
            applyHighlightColor(
                refs = verseNumbers.map { verseNumber ->
                    VerseRef(
                        chapter = chapter,
                        verseNumber = verseNumber,
                    )
                },
                color = HighlightColor.Preset(color),
            )
        }
        koin.get<SaveVerseNote>()(
            noteId = null,
            chapter = chapter,
            verseNumbers = listOf(NOTED_VERSE),
            text = getSampleNote(language),
            drawingEdit = NoteDrawingEdit.Keep,
        )
    }

    private suspend fun markSampleEpisodesListened(language: Language) {
        val markEpisodeListened = koin.get<MarkEpisodeListened>()
        sampleListenedEpisodes.forEach { (bookId, count) ->
            repeat(count) { episode ->
                markEpisodeListened(
                    bookId = bookId,
                    episode = episode,
                    language = language,
                )
            }
        }
    }

    private suspend fun generateSampleStudy() {
        val passages = koin
            .get<GetDayPassagesForDayStudyUseCase>()(
            weekNumber = SAMPLE_WEEK,
            dayNumber = SAMPLE_DAY,
            readingPlanType = ReadingPlanType.BOOKS,
        ).filterNotNull()
            .first()
        // Why: rewarded, as a study a free user unlocks; the cache it fills is the same for every user.
        koin
            .get<GetDayStudyUseCase>()(
            passages = passages,
            isRewarded = true,
        ).filterIsInstance<DayStudyGenerationEventModel.Completed>()
            .first()
    }

    private suspend fun markSampleDaysRead(planStart: Long) {
        val updateDayReadStatus = koin.get<UpdateDayReadStatusUseCase>()
        repeat(reader.readDays) { dayIndex ->
            clock.pinnedTimestamp = planStart + (dayIndex + 1).days.inWholeMilliseconds
            updateDayReadStatus(
                weekNumber = dayIndex / DAYS_PER_WEEK + 1,
                dayNumber = dayIndex % DAYS_PER_WEEK + 1,
                isRead = true,
                readingPlanType = ReadingPlanType.BOOKS,
            )
        }
        clock.pinnedTimestamp = null
    }

    // Why: the Play day shot's note on Genesis 1-3, so the day shows what its notes field is for.
    private fun getSampleNote(language: Language): String = when (language) {
        Language.PORTUGUESE_BRAZIL ->
            "Seis dias de \"era bom\", e a primeira coisa chamada de não boa é estar sozinho. " +
                "Não era essa a ordem que eu esperava."

        Language.SPANISH ->
            "Seis días de \"era bueno\", y lo primero que se llama no bueno es estar solo. No " +
                "era ese el orden que yo esperaba."

        Language.ENGLISH ->
            "Six days of \"it is good\", and the first thing called not good is being alone. " +
                "That is not the order I expected."
    }

    private companion object {
        const val DAYS_PER_WEEK = 7
        const val NOTED_VERSE = 3
    }
}
