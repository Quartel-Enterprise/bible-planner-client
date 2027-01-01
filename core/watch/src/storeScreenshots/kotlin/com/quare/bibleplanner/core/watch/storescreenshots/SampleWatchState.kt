package com.quare.bibleplanner.core.watch.storescreenshots

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.emptyPreferences
import com.quare.bibleplanner.core.books.data.provider.BookMapsProvider
import com.quare.bibleplanner.core.books.util.getBookName
import com.quare.bibleplanner.core.chapterlistening.domain.model.ChapterListeningSettingsModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.ListeningSleepTimerOption
import com.quare.bibleplanner.core.episodes.domain.model.ContinueEpisodeKind
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeLanguageDetailsModel
import com.quare.bibleplanner.core.episodes.domain.model.calculateMinutes
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.model.plan.ChapterModel
import com.quare.bibleplanner.core.model.plan.DayTimingState
import com.quare.bibleplanner.core.model.plan.PassageModel
import com.quare.bibleplanner.core.model.plan.PlanDayLocationModel
import com.quare.bibleplanner.core.model.plan.PlanMode
import com.quare.bibleplanner.core.model.plan.ReadingPlanType
import com.quare.bibleplanner.core.plan.data.datasource.PlanLocalDataSource
import com.quare.bibleplanner.core.plan.data.mapper.ChaptersRangeMapper
import com.quare.bibleplanner.core.plan.data.mapper.WeekPlanDtoToModelMapper
import com.quare.bibleplanner.core.watch.domain.model.WatchAudioDeviceModel
import com.quare.bibleplanner.core.watch.domain.model.WatchVerseModel
import com.quare.bibleplanner.core.watch.presentation.daycomplete.WatchDayCompleteUiState
import com.quare.bibleplanner.core.watch.presentation.episodelist.WatchEpisodeListUiState
import com.quare.bibleplanner.core.watch.presentation.episodelist.WatchEpisodeRowModel
import com.quare.bibleplanner.core.watch.presentation.episodelist.WatchEpisodeRowStatus
import com.quare.bibleplanner.core.watch.presentation.episodelist.WatchEpisodeSeriesModel
import com.quare.bibleplanner.core.watch.presentation.episodeplayer.WatchEpisodePlayerUiState
import com.quare.bibleplanner.core.watch.presentation.episodeplayer.WatchNextEpisodeModel
import com.quare.bibleplanner.core.watch.presentation.episodes.WatchEpisodesUiState
import com.quare.bibleplanner.core.watch.presentation.listening.WatchListeningUiState
import com.quare.bibleplanner.core.watch.presentation.reader.WatchReaderContent
import com.quare.bibleplanner.core.watch.presentation.reader.WatchReaderUiState
import com.quare.bibleplanner.core.watch.presentation.today.WatchTodayUiState
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking

/*
 * Why: both watches' store screenshots draw these states, so their listings show one reading: the Robolectric tests of
 * :wearApp and :watchShared's build for the captures compile this folder. It is the sample reading of the other captures
 * (shared/src/storeScreenshots, which only a build made for the captures has, and the phone's *SampleData): the plan
 * after 108 days (StoreScreenshotsReader.WEEKS_IN), Genesis 1 in the reader and the player (StoreScreenshotsBible),
 * Exodus' next episode, Genesis' episodes and its free introduction (StoreScreenshotsEpisodes). Keep them in step.
 */
private const val READ_DAYS = 108
private const val GENESIS_1_VERSES = 31
private const val SPOKEN_VERSE = 3
private val emptyDataStore = object : DataStore<Preferences> {
    override val data: Flow<Preferences> = flowOf(emptyPreferences())

    override suspend fun updateData(transform: suspend (t: Preferences) -> Preferences): Preferences =
        error("Unexpected call")
}
private val sampleOutputDevice = WatchAudioDeviceModel(
    name = "Headphones",
    isWatchSpeaker = false,
)
private val texts = mapOf(
    "en-US" to SampleTexts(
        versionId = "WEB",
        verses = listOf(
            "In the beginning, God created the heavens and the earth.",
            "The earth was formless and empty. Darkness was on the surface of the deep and God's " +
                "Spirit was hovering over the surface of the waters.",
            "God said, \"Let there be light,\" and there was light.",
            "God saw the light, and saw that it was good. God divided the light from the darkness.",
        ),
        spokenWord = "light",
        nextEpisode = "The Book of the Covenant",
        introductionCaption = "It's the story of all humanity.",
    ),
    "pt-BR" to SampleTexts(
        versionId = "ACF",
        verses = listOf(
            "No princípio criou Deus os céus e a terra.",
            "E a terra era sem forma e vazia; e havia trevas sobre a face do abismo; e o Espírito de " +
                "Deus se movia sobre a face das águas.",
            "E disse Deus: Haja luz; e houve luz.",
            "E viu Deus que era boa a luz; e fez Deus separação entre a luz e as trevas.",
        ),
        spokenWord = "luz",
        nextEpisode = "O livro da aliança",
        introductionCaption = "É a história da humanidade inteira.",
    ),
    "es" to SampleTexts(
        versionId = "RVR",
        verses = listOf(
            "En el principio creó Dios los cielos y la tierra.",
            "Y la tierra estaba desordenada y vacía, y las tinieblas estaban sobre la faz del abismo, " +
                "y el Espíritu de Dios se movía sobre la faz de las aguas.",
            "Y dijo Dios: Sea la luz; y fue la luz.",
            "Y vio Dios que la luz era buena; y apartó Dios la luz de las tinieblas.",
        ),
        spokenWord = "luz",
        nextEpisode = "El libro del pacto",
        introductionCaption = "Es la historia de toda la humanidad.",
    ),
)

/*
 * Why: the day comes from the app's own plan, as on the other devices, so it can't drift from theirs. Read once, since the
 * screens ask for it while they compose.
 */
internal val sampleToday: WatchTodayUiState.Reading by lazy(::createSampleToday)

private fun createSampleToday(): WatchTodayUiState.Reading {
    val mapper = WeekPlanDtoToModelMapper(
        bookMapsProvider = BookMapsProvider(),
        chaptersRangeMapper = ChaptersRangeMapper(),
    )
    val weeks = runBlocking { PlanLocalDataSource(emptyDataStore).getPlans(ReadingPlanType.BOOKS) }.map(mapper::map)
    val days = weeks.flatMap { week -> week.days.map { day -> week.number to day } }
    val (weekNumber, day) = days[READ_DAYS]
    return WatchTodayUiState.Reading(
        mode = PlanMode.OnTrack,
        day = PlanDayLocationModel(
            dayNumber = day.number,
            weekNumber = weekNumber,
            readingPlanType = ReadingPlanType.BOOKS,
        ),
        dayIndex = READ_DAYS + 1,
        totalDays = days.size,
        passages = day.passages,
        streakDays = READ_DAYS,
        queuedMarks = null,
    )
}

internal fun createSampleDayComplete(): WatchDayCompleteUiState.Loaded = WatchDayCompleteUiState.Loaded(
    timing = DayTimingState.ON_TIME,
    passages = sampleToday.passages,
    streakDays = READ_DAYS + 1,
)

// Why: the plan's first day, Genesis 1-3, as the readers of the other captures.
internal fun createSampleReader(tag: String): WatchReaderUiState.Loaded {
    val sample = texts.getValue(tag)
    return WatchReaderUiState.Loaded(
        passage = createGenesis(chapterNumber = 1),
        versionId = sample.versionId,
        position = 1,
        totalPassages = 3,
        nextPassage = createGenesis(chapterNumber = 2),
        content = WatchReaderContent.Verses(
            sample.verses.mapIndexed { index, text ->
                WatchVerseModel(
                    number = index + 1,
                    text = text,
                )
            },
        ),
    )
}

internal fun createSampleListening(tag: String): WatchListeningUiState {
    val sample = texts.getValue(tag)
    val verse = sample.verses[SPOKEN_VERSE - 1]
    val wordStart = verse.indexOf(sample.spokenWord)
    return WatchListeningUiState.Player(
        title = "${BookId.GEN.getBookName()} 1",
        verseNumber = SPOKEN_VERSE,
        lastVerseNumber = GENESIS_1_VERSES,
        verseText = verse,
        readRange = wordStart until wordStart + sample.spokenWord.length,
        isPlaying = true,
        remainingMinutes = 4,
        progress = 0.1f,
        nextTitle = "${BookId.GEN.getBookName()} 2",
        outputDevice = sampleOutputDevice,
        settings = ChapterListeningSettingsModel(
            speed = ChapterListeningSettingsModel.DEFAULT_SPEED,
            isAutoNextEnabled = true,
            isWordHighlightEnabled = true,
        ),
        sleepTimer = ListeningSleepTimerOption.OFF,
    )
}

internal fun createSampleEpisodes(tag: String): WatchEpisodesUiState = createStartingEpisode(
    bookId = BookId.EXO,
    episodeNumber = 9,
    title = texts.getValue(tag).nextEpisode,
    minutes = 12,
)

// Why: the App Store asks a screenshot to say when what it shows is paid for, and this episode is free.
internal fun createSampleFreeEpisode(tag: String): WatchEpisodesUiState = createStartingEpisode(
    bookId = BookId.GEN,
    episodeNumber = 0,
    title = sampleGenesisEpisodes.first().getTitle(tag),
    minutes = 4,
)

// Why: every episode of Genesis listened to, since the home's next one is Exodus' ninth.
internal fun createSampleEpisodeList(
    tag: String,
    coverUrl: String?,
): WatchEpisodeListUiState = WatchEpisodeListUiState.Loaded(
    series = listOf(
        WatchEpisodeSeriesModel(
            bookId = BookId.GEN,
            coverUrl = coverUrl,
            completedCount = sampleGenesisEpisodes.size,
            episodeCount = sampleGenesisEpisodes.size,
            rows = sampleGenesisEpisodes.mapIndexed { number, episode ->
                val title = episode.getTitle(tag)
                WatchEpisodeRowModel(
                    number = number,
                    title = title,
                    minutes = EpisodeLanguageDetailsModel(
                        title = title,
                        durationSeconds = episode.seconds,
                        thumbnailUrl = null,
                    ).calculateMinutes(),
                    status = WatchEpisodeRowStatus.COMPLETED,
                )
            },
        ),
    ),
)

internal fun createSampleEpisodePlayer(
    tag: String,
    coverUrl: String?,
): WatchEpisodePlayerUiState = WatchEpisodePlayerUiState.Player(
    bookId = BookId.GEN,
    episodeNumber = 0,
    episodeCount = sampleGenesisEpisodes.size,
    title = sampleGenesisEpisodes.first().getTitle(tag),
    coverUrl = coverUrl,
    caption = texts.getValue(tag).introductionCaption,
    isPlaying = true,
    positionSeconds = 96,
    durationSeconds = sampleGenesisEpisodes.first().seconds.toLong(),
    progress = 96f / sampleGenesisEpisodes.first().seconds,
    speed = 1f,
    sleepTimer = ListeningSleepTimerOption.OFF,
    isCaptionShown = true,
    isCompleted = false,
    chapterNumber = null,
    nextEpisode = WatchNextEpisodeModel(
        number = 1,
        title = sampleGenesisEpisodes[1].getTitle(tag),
    ),
    outputDevice = sampleOutputDevice,
)

private fun createStartingEpisode(
    bookId: BookId,
    episodeNumber: Int,
    title: String,
    minutes: Int,
): WatchEpisodesUiState = WatchEpisodesUiState.Loaded(
    bookId = bookId,
    episodeNumber = episodeNumber,
    title = title,
    minutes = minutes,
    kind = ContinueEpisodeKind.START,
)

private fun createGenesis(chapterNumber: Int): PassageModel = PassageModel(
    bookId = BookId.GEN,
    chapters = listOf(
        ChapterModel(
            number = chapterNumber,
            startVerse = null,
            endVerse = null,
            bookId = BookId.GEN,
        ),
    ),
    isRead = false,
    chapterRanges = chapterNumber.toString(),
)
