package com.quare.bibleplanner.android.feature.episodes.screenshots

import com.quare.bibleplanner.core.books.presentation.model.BookGroup
import com.quare.bibleplanner.core.books.presentation.model.BookVoiceSearchState
import com.quare.bibleplanner.core.chapterlistening.domain.model.ListeningSleepTimerOption
import com.quare.bibleplanner.core.episodes.domain.model.ActiveSceneModel
import com.quare.bibleplanner.core.episodes.domain.model.ContinueEpisodeKind
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeSuggestionReason
import com.quare.bibleplanner.core.episodes.domain.model.SceneMotionModel
import com.quare.bibleplanner.core.episodes.domain.model.TimelineFrameModel
import com.quare.bibleplanner.core.episodes.domain.model.TimelineSceneModel
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.search.presentation.model.FilterOptionModel
import com.quare.bibleplanner.core.utils.locale.Language
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeBookAccess
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeBookGroupUiModel
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeBookUiModel
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeFilterType
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeNextUiModel
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodePlayerStatus
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodePlayerUiState
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeRowDownload
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeRowPlayback
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeRowUiModel
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeSleepTimerUiModel
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeSpeedControlUiModel
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeSubtitleUiModel
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodesContinueUiModel
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodesUiState
import kotlin.time.Duration.Companion.seconds

// The Play shots' episodes: the published series' own names, counts, titles and lengths (bible-planner-media), and
// the covers and drawings prepare-pictures.mjs brings, or the versioned scripts/store-screenshots/episodes in a checkout
// without them. The Apple seed has the same series (shared/src/storeScreenshots, StoreScreenshotsEpisodes): keep both in
// sync.

private const val EPISODES_DIRECTORY_PROPERTY = "playArt.episodesDir"
private const val SECONDS_PER_MINUTE = 60
private const val FULL_PERCENT = 100
private const val GENESIS_EPISODES = 16
private const val POSITION_SECONDS = 96
private const val NEXT_EXODUS_MINUTES = 14
private val pentateuch = listOf(
    SampleSeries(
        bookId = BookId.GEN,
        slug = "genesis",
        names = createSampleTexts(
            english = "Genesis",
            portuguese = "Gênesis",
            spanish = "Génesis",
        ),
        episodeCount = GENESIS_EPISODES,
        listenedCount = GENESIS_EPISODES,
    ),
    SampleSeries(
        bookId = BookId.EXO,
        slug = "exodus",
        names = createSampleTexts(
            english = "Exodus",
            portuguese = "Êxodo",
            spanish = "Éxodo",
        ),
        episodeCount = 13,
        listenedCount = 9,
    ),
    SampleSeries(
        bookId = BookId.LEV,
        slug = "leviticus",
        names = createSampleTexts(
            english = "Leviticus",
            portuguese = "Levítico",
            spanish = "Levítico",
        ),
        episodeCount = 8,
        listenedCount = 2,
    ),
    SampleSeries(
        bookId = BookId.NUM,
        slug = "numbers",
        names = createSampleTexts(
            english = "Numbers",
            portuguese = "Números",
            spanish = "Números",
        ),
        episodeCount = 13,
        listenedCount = 0,
    ),
    SampleSeries(
        bookId = BookId.DEU,
        slug = "deuteronomy",
        names = createSampleTexts(
            english = "Deuteronomy",
            portuguese = "Deuteronômio",
            spanish = "Deuteronomio",
        ),
        episodeCount = 10,
        listenedCount = 0,
    ),
)
private val nextExodusTitles = createSampleTexts(
    english = "The Book of the Covenant",
    portuguese = "O livro da aliança",
    spanish = "El libro del pacto",
)
private val historicalBooks = listOf(
    SampleSeries(
        bookId = BookId.JOS,
        slug = "joshua",
        names = createSampleTexts(
            english = "Joshua",
            portuguese = "Josué",
            spanish = "Josué",
        ),
        episodeCount = 8,
        listenedCount = 0,
    ),
    SampleSeries(
        bookId = BookId.JDG,
        slug = "judges",
        names = createSampleTexts(
            english = "Judges",
            portuguese = "Juízes",
            spanish = "Jueces",
        ),
        episodeCount = 10,
        listenedCount = 0,
    ),
    SampleSeries(
        bookId = BookId.RUT,
        slug = "ruth",
        names = createSampleTexts(
            english = "Ruth",
            portuguese = "Rute",
            spanish = "Rut",
        ),
        episodeCount = 2,
        listenedCount = 0,
    ),
)
private val genesisEpisodes = listOf(
    SampleEpisode(
        titles = createSampleTexts(
            english = "Before We Begin",
            portuguese = "Antes de começar",
            spanish = "Antes de empezar",
        ),
        chapters = null,
        seconds = 225,
    ),
    SampleEpisode(
        titles = createSampleTexts(
            english = "In the Beginning",
            portuguese = "No princípio",
            spanish = "En el principio",
        ),
        chapters = 1..2,
        seconds = 751,
    ),
    SampleEpisode(
        titles = createSampleTexts(
            english = "The Fall",
            portuguese = "A queda",
            spanish = "La caída",
        ),
        chapters = 3..5,
        seconds = 861,
    ),
    SampleEpisode(
        titles = createSampleTexts(
            english = "The Flood",
            portuguese = "O dilúvio",
            spanish = "El diluvio",
        ),
        chapters = 6..9,
        seconds = 865,
    ),
    SampleEpisode(
        titles = createSampleTexts(
            english = "Babel and the Nations",
            portuguese = "Babel e as nações",
            spanish = "Babel y las naciones",
        ),
        chapters = 10..11,
        seconds = 796,
    ),
)
private val subtitles = createSampleTexts(
    english = "It's the story of all humanity.",
    portuguese = "É a história da humanidade inteira.",
    spanish = "Es la historia de toda la humanidad.",
)
private val languages = mapOf(
    "en-US" to Language.ENGLISH,
    "pt-BR" to Language.PORTUGUESE_BRAZIL,
    "es" to Language.SPANISH,
)

internal fun sampleEpisodesUiState(locale: String): EpisodesUiState = EpisodesUiState.Loaded(
    searchQuery = "",
    continueListening = createContinueListening(locale),
    groups = listOf(
        EpisodeBookGroupUiModel(
            group = BookGroup.Pentateuch,
            books = pentateuch.map { series -> series.toUiModel(locale) },
        ),
        EpisodeBookGroupUiModel(
            group = BookGroup.HistoricalBooks,
            books = historicalBooks.map { series -> series.toUiModel(locale) },
        ),
    ),
    searchEpisodes = emptyList(),
    searchNotice = null,
    searchCorrection = null,
    isSearchEmpty = false,
    isFilterEmpty = false,
    sortOrder = null,
    sortedBooks = emptyList(),
    isSortMenuVisible = false,
    filterOptions = EpisodeFilterType.entries.map { type ->
        FilterOptionModel(
            type = type,
            isSelected = false,
        )
    },
    isFilterMenuVisible = false,
    hasFailedSeries = false,
    areCoverAnimationsEnabled = false,
    voiceSearch = BookVoiceSearchState.Hidden,
    microphonePicker = null,
)

// Why: the card the app draws for this progress, Exodus' first episode not heard yet, as the Apple shots show it.
private fun createContinueListening(locale: String): EpisodesContinueUiModel {
    val exodus = pentateuch[1]
    return EpisodesContinueUiModel(
        bookId = exodus.bookId,
        bookName = exodus.names.getValue(locale),
        episodeNumber = exodus.listenedCount,
        title = nextExodusTitles.getValue(locale),
        thumbnailUrl = getPicturePath("exodus_9"),
        progressPercent = 0,
        durationMinutes = NEXT_EXODUS_MINUTES,
        kind = ContinueEpisodeKind.START,
        reason = EpisodeSuggestionReason.UP_NEXT,
        isTabIntroduced = true,
        isFree = false,
        isLocked = false,
        isFinished = false,
        proContinuation = null,
    )
}

internal fun sampleEpisodePlayerUiState(locale: String): EpisodePlayerUiState {
    val introduction = genesisEpisodes.first()
    val next = genesisEpisodes[1]
    val language = languages.getValue(locale)
    return EpisodePlayerUiState.Loaded(
        bookId = BookId.GEN,
        bookName = pentateuch.first().names.getValue(locale),
        episodeNumber = 0,
        episodeCount = GENESIS_EPISODES,
        finishedCount = 0,
        title = introduction.titles.getValue(locale),
        firstChapter = null,
        lastChapter = null,
        status = EpisodePlayerStatus.PLAYING,
        failure = null,
        position = POSITION_SECONDS.seconds,
        duration = introduction.seconds.seconds,
        isAudioOnly = false,
        isTranscriptOpen = false,
        frame = TimelineFrameModel(
            scenes = listOf(
                ActiveSceneModel(
                    scene = TimelineSceneModel(
                        imageUrl = getPicturePath("origins"),
                        imageCacheKey = "origins",
                        motion = SceneMotionModel.ZOOM_IN,
                        fromSeconds = 0.0,
                        toSeconds = introduction.seconds.toDouble(),
                    ),
                    progress = 0.0,
                ),
            ),
            elements = emptyList(),
            cue = null,
            speakerId = null,
            lineNumber = null,
        ),
        subtitle = EpisodeSubtitleUiModel(
            // What the guide says over the scene in the free introduction.
            text = subtitles.getValue(locale),
            speakerName = null,
        ),
        speakerName = null,
        transcript = emptyList(),
        currentLineNumber = null,
        timelineParts = emptyList(),
        currentTimelinePartIndex = null,
        isSubtitlesEnabled = true,
        isSpeakerNameShown = false,
        isAutoPlayNextEnabled = true,
        isTheaterModeEnabled = false,
        language = language,
        languages = Language.entries,
        speed = 1f,
        speedControl = EpisodeSpeedControlUiModel(
            presets = listOf(1f, 1.5f, 2f),
            min = 0.5f,
            max = 2f,
            step = 0.25f,
            slower = 0.75f,
            faster = 1.25f,
        ),
        sleepTimer = EpisodeSleepTimerUiModel(
            selectedOption = ListeningSleepTimerOption.OFF,
            options = ListeningSleepTimerOption.entries,
            remaining = null,
        ),
        openSheet = null,
        nextEpisode = EpisodeNextUiModel(
            number = 1,
            title = next.titles.getValue(locale),
            firstChapter = next.chapters?.first,
            lastChapter = next.chapters?.last,
            durationMinutes = next.wholeMinutes,
            isLocked = false,
        ),
        hasPreviousEpisode = false,
        episodes = genesisEpisodes.mapIndexed { number, episode ->
            episode.toRow(
                number = number,
                locale = locale,
            )
        },
        isFinished = false,
        vote = null,
        download = EpisodeRowDownload.NotDownloaded,
        countdownSeconds = null,
        shareLink = "",
        shareLinkAtPosition = null,
        pendingCelebrationEpisodeCount = null,
        shortcuts = emptyList(),
        shortcutEdit = null,
    )
}

// Why: rounded up, as the app's episode rows show a length (EpisodeRowMapper).
private val SampleEpisode.rowMinutes: Int get() = (seconds + SECONDS_PER_MINUTE - 1) / SECONDS_PER_MINUTE

// Why: whole minutes, as the app's next-episode card shows a length (EpisodePlayerUiStateMapper).
private val SampleEpisode.wholeMinutes: Int get() = seconds / SECONDS_PER_MINUTE

// Why: a scene with no words on it, since a painted thumbnail carries its title in one language.
private fun SampleEpisode.toRow(
    number: Int,
    locale: String,
): EpisodeRowUiModel = EpisodeRowUiModel(
    number = number,
    title = titles.getValue(locale),
    thumbnailUrl = getPicturePath("episode_$number"),
    firstChapter = chapters?.first,
    lastChapter = chapters?.last,
    durationMinutes = rowMinutes,
    progressPercent = if (number == 0) FULL_PERCENT * POSITION_SECONDS / seconds else 0,
    isFinished = false,
    isLocked = false,
    playback = if (number == 0) EpisodeRowPlayback.PLAYING else EpisodeRowPlayback.NONE,
    download = EpisodeRowDownload.NotDownloaded,
)

private fun SampleSeries.toUiModel(locale: String): EpisodeBookUiModel = EpisodeBookUiModel(
    bookId = bookId,
    name = names.getValue(locale),
    coverUrl = getPicturePath(slug),
    listenedCount = listenedCount,
    episodeCount = episodeCount,
    percent = FULL_PERCENT * listenedCount / episodeCount,
    isCompleted = listenedCount == episodeCount,
    isComingSoon = false,
    unstartedAccess = EpisodeBookAccess.INCLUDED.takeIf { listenedCount == 0 },
)

private fun getPicturePath(name: String): String = checkNotNull(System.getProperty(EPISODES_DIRECTORY_PROPERTY)) {
    "$EPISODES_DIRECTORY_PROPERTY is not set: configurePlayStoreScreenshots sets it"
} + "/$name.webp"
