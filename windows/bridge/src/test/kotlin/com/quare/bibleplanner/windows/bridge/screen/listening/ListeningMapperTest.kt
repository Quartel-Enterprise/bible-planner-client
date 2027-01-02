package com.quare.bibleplanner.windows.bridge.screen.listening

import com.quare.bibleplanner.core.chapterlistening.domain.model.ListeningSleepTimerOption
import com.quare.bibleplanner.core.chapterlistening.domain.model.ListeningStatusModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.ListeningWordTargetModel
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.model.book.ChapterLocationModel
import com.quare.bibleplanner.feature.read.presentation.listening.miniplayer.ListeningMiniPlayerUiAction
import com.quare.bibleplanner.feature.read.presentation.listening.miniplayer.ListeningMiniPlayerUiState
import com.quare.bibleplanner.feature.read.presentation.listening.model.ListeningDayProgressUiModel
import com.quare.bibleplanner.feature.read.presentation.listening.model.ListeningEntrySource
import com.quare.bibleplanner.feature.read.presentation.listening.model.ListeningFinishOfferUiModel
import com.quare.bibleplanner.feature.read.presentation.listening.model.ListeningMiniPlayerUiEvent
import com.quare.bibleplanner.feature.read.presentation.listening.model.ListeningPlayerUiModel
import com.quare.bibleplanner.feature.read.presentation.listening.model.ListeningWordTarget
import com.quare.bibleplanner.feature.read.presentation.listening.model.ReadListeningUiEvent
import com.quare.bibleplanner.feature.read.presentation.listening.model.ReadListeningUiState
import com.quare.bibleplanner.feature.read.presentation.listening.player.ChapterListeningPlayerUiEvent
import com.quare.bibleplanner.feature.read.presentation.listening.player.ChapterListeningPlayerUiState
import com.quare.bibleplanner.feature.read.presentation.listening.player.ListeningSleepTimerUiModel
import com.quare.bibleplanner.windows.bridge.screen.reader.ChapterLinkState
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

internal class ListeningMapperTest {
    private val mapper = ListeningMapper()
    private val todayChapters = listOf(2, 3, 4).map(::chapter)

    @Test
    fun `GIVEN nothing playing WHEN mapping the mini player THEN there is no session`() {
        // Given
        val state = ListeningMiniPlayerUiState(player = null)

        // When
        val mapped = mapper.mapMiniPlayer(state)

        // Then
        assertEquals(MiniPlayerState(session = null), mapped)
    }

    @Test
    fun `GIVEN a chapter playing WHEN mapping the mini player THEN has its whole session`() {
        // Given
        val state = ListeningMiniPlayerUiState(player = player())

        // When
        val mapped = mapper.mapMiniPlayer(state)

        // Then
        assertEquals(MiniPlayerState(session = listeningSession), mapped)
    }

    @Test
    fun `GIVEN a session without what is optional WHEN mapping it THEN each is null`() {
        // Given
        val state = ListeningMiniPlayerUiState(
            player = player(
                verseNumber = null,
                verseText = null,
                spokenWord = null,
                dayProgress = null,
                lockedChapter = null,
            ),
        )

        // When
        val session = mapper.mapMiniPlayer(state).session

        // Then
        assertEquals(
            listeningSession.copy(
                verseNumber = null,
                verseText = null,
                word = null,
                day = null,
                lockedChapter = null,
            ),
            session,
        )
    }

    @Test
    fun `GIVEN each target of the word WHEN mapping the session THEN only the texts have offsets`() {
        // Given
        val states = listOf(
            ListeningWordTargetModel.ChapterBook,
            ListeningWordTargetModel.ChapterNumber,
            ListeningWordTargetModel.Heading(3..8),
            ListeningWordTargetModel.Verse(0..2),
        ).map { word -> ListeningMiniPlayerUiState(player = player(spokenWord = word)) }

        // When
        val words = states.map { state -> mapper.mapMiniPlayer(state).session?.word }

        // Then
        assertEquals(
            listOf<ListeningWordState?>(
                ListeningWordState(
                    target = ListeningWordTarget.CHAPTER_BOOK,
                    start = 0,
                    end = 0,
                ),
                ListeningWordState(
                    target = ListeningWordTarget.CHAPTER_NUMBER,
                    start = 0,
                    end = 0,
                ),
                ListeningWordState(
                    target = ListeningWordTarget.HEADING,
                    start = 3,
                    end = 9,
                ),
                ListeningWordState(
                    target = ListeningWordTarget.VERSE,
                    start = 0,
                    end = 3,
                ),
            ),
            words,
        )
    }

    @Test
    fun `GIVEN each chapter of the reading of today WHEN mapping the session THEN counts it from 1`() {
        // Given
        val states = todayChapters.indices.map { index ->
            ListeningMiniPlayerUiState(player = player(dayProgress = dayProgress(currentIndex = index)))
        }

        // When
        val days = states.map { state -> mapper.mapMiniPlayer(state).session?.day }

        // Then
        assertEquals(
            listOf<ListeningDayState?>(
                ListeningDayState(
                    chapter = 1,
                    chapterCount = 3,
                ),
                ListeningDayState(
                    chapter = 2,
                    chapterCount = 3,
                ),
                ListeningDayState(
                    chapter = 3,
                    chapterCount = 3,
                ),
            ),
            days,
        )
    }

    @Test
    fun `GIVEN each status WHEN mapping the session THEN has it`() {
        // Given
        val states = ListeningStatusModel.entries.map { status ->
            ListeningMiniPlayerUiState(player = player(status = status))
        }

        // When
        val statuses = states.mapNotNull { state -> mapper.mapMiniPlayer(state).session?.status }

        // Then
        assertEquals(ListeningStatusModel.entries.toList(), statuses)
    }

    @Test
    fun `GIVEN each event of the mini player WHEN mapping it THEN is the one of the shared mini player`() {
        // Given
        val events = listOf(
            MiniPlayerEvent.Open,
            MiniPlayerEvent.PlayPause,
            MiniPlayerEvent.NextVerse,
            MiniPlayerEvent.Solve,
            MiniPlayerEvent.Unlock,
            MiniPlayerEvent.Close,
        )

        // When
        val mapped = events.map(mapper::mapMiniPlayerEvent)

        // Then
        assertEquals(
            listOf<ListeningMiniPlayerUiEvent>(
                ReadListeningUiEvent.OnMiniPlayerClick,
                ReadListeningUiEvent.OnPlayPauseClick,
                ReadListeningUiEvent.OnNextVerseClick,
                ReadListeningUiEvent.OnUnavailableActionClick,
                ReadListeningUiEvent.OnUnlockNextClick,
                ReadListeningUiEvent.OnCloseClick,
            ),
            mapped,
        )
    }

    @Test
    fun `GIVEN the sleep timer ending WHEN mapping the action THEN tells it ended`() {
        // Given
        val action = ListeningMiniPlayerUiAction.ShowSleepTimerEnded

        // When
        val mapped = mapper.mapMiniPlayerAction(action)

        // Then
        assertEquals(MiniPlayerAction.SleepTimerEnded, mapped)
    }

    @Test
    fun `GIVEN a chapter playing between two WHEN mapping the player THEN has the session and its settings`() {
        // Given
        val state = playerState()

        // When
        val mapped = mapper.mapPlayer(state)

        // Then
        assertEquals(
            PlayerState(
                session = listeningSession,
                previous = ChapterLinkState(
                    bookId = "GEN",
                    chapterNumber = 2,
                ),
                next = ChapterLinkState(
                    bookId = "EXO",
                    chapterNumber = 1,
                ),
                speed = 1.25f,
                speeds = listOf(0.75f, 1.25f),
                sleepTimer = SleepTimerState(
                    option = ListeningSleepTimerOption.FIFTEEN_MINUTES,
                    remaining = "14:59",
                ),
                isAutoNextOn = true,
                isWordHighlightOn = false,
                canSkip = true,
                skipKeys = listOf(
                    "left" to -5,
                    "right" to 5,
                    "j" to -10,
                    "l" to 10,
                ).map { (key, seconds) ->
                    SkipKeyState(
                        key = key,
                        seconds = seconds,
                    )
                },
            ),
            mapped,
        )
    }

    @Test
    fun `GIVEN nothing playing WHEN mapping the player THEN has no session and no chapters around it`() {
        // Given
        val state = playerState(
            player = null,
            previousChapter = null,
            nextChapter = null,
        )

        // When
        val mapped = mapper.mapPlayer(state)

        // Then
        assertNull(mapped.session)
        assertNull(mapped.previous)
        assertNull(mapped.next)
    }

    @Test
    fun `GIVEN no position to skip from WHEN mapping the player THEN skips nothing`() {
        // Given
        val states = listOf(
            playerState(player = null),
            playerState(player = player(status = ListeningStatusModel.PREPARING)),
        )

        // When
        val canSkip = states.map { state -> mapper.mapPlayer(state).canSkip }

        // Then
        assertEquals(listOf(false, false), canSkip)
    }

    @Test
    fun `GIVEN only the word highlight on WHEN mapping the player THEN auto next is off`() {
        // Given
        val state = playerState(
            isAutoNextEnabled = false,
            isWordHighlightEnabled = true,
        )

        // When
        val mapped = mapper.mapPlayer(state)

        // Then
        assertEquals(false, mapped.isAutoNextOn)
        assertEquals(true, mapped.isWordHighlightOn)
    }

    @Test
    fun `GIVEN a sleep timer that counts nothing down WHEN mapping the player THEN has no remaining time`() {
        // Given
        val state = playerState(
            sleepTimerOption = ListeningSleepTimerOption.END_OF_CHAPTER,
            sleepTimerRemaining = null,
        )

        // When
        val sleepTimer = mapper.mapPlayer(state).sleepTimer

        // Then
        assertEquals(
            SleepTimerState(
                option = ListeningSleepTimerOption.END_OF_CHAPTER,
                remaining = null,
            ),
            sleepTimer,
        )
    }

    @Test
    fun `GIVEN each event of the player WHEN mapping it THEN is the one of the shared player`() {
        // Given
        val events = listOf(
            PlayerEvent.PlayPause,
            PlayerEvent.PreviousVerse,
            PlayerEvent.NextVerse,
            PlayerEvent.PreviousChapter,
            PlayerEvent.NextChapter,
            PlayerEvent.Seek(fraction = 0.5f),
            PlayerEvent.SkipBy(
                seconds = -10,
                isRepeat = true,
            ),
            PlayerEvent.SetSpeed(speed = 1.25f),
            PlayerEvent.SetSleepTimer(option = ListeningSleepTimerOption.THIRTY_MINUTES),
            PlayerEvent.SetAutoNext(isOn = true),
            PlayerEvent.SetWordHighlight(isOn = false),
            PlayerEvent.Solve,
            PlayerEvent.Unlock,
            PlayerEvent.Back,
        )

        // When
        val mapped = events.map(mapper::mapPlayerEvent)

        // Then
        assertEquals(
            listOf(
                ChapterListeningPlayerUiEvent.OnPlayPauseClick,
                ChapterListeningPlayerUiEvent.OnPreviousVerseClick,
                ChapterListeningPlayerUiEvent.OnNextVerseClick,
                ChapterListeningPlayerUiEvent.OnPreviousChapterClick,
                ChapterListeningPlayerUiEvent.OnNextChapterClick,
                ChapterListeningPlayerUiEvent.OnSeek(fraction = 0.5f),
                ChapterListeningPlayerUiEvent.OnSkipBy(
                    seconds = -10,
                    isRepeat = true,
                ),
                ChapterListeningPlayerUiEvent.OnSpeedClick(speed = 1.25f),
                ChapterListeningPlayerUiEvent.OnSleepTimerClick(option = ListeningSleepTimerOption.THIRTY_MINUTES),
                ChapterListeningPlayerUiEvent.OnAutoNextToggle(isEnabled = true),
                ChapterListeningPlayerUiEvent.OnWordHighlightToggle(isEnabled = false),
                ChapterListeningPlayerUiEvent.OnUnavailableActionClick,
                ChapterListeningPlayerUiEvent.OnUnlockClick,
                ChapterListeningPlayerUiEvent.OnDismiss,
            ),
            mapped,
        )
    }

    @Test
    fun `GIVEN a chapter that holds the audio WHEN mapping the reader THEN has its session`() {
        // Given
        val state = readerState(
            player = player(),
            miniPlayer = player(),
        )

        // When
        val mapped = mapper.mapReader(state)

        // Then
        assertEquals(
            ReaderListeningState(
                isAvailable = true,
                session = listeningSession,
                finishedChapter = null,
                playingChapter = null,
            ),
            mapped,
        )
    }

    @Test
    fun `GIVEN an episode playing over the chapter WHEN mapping the reader THEN there is no session`() {
        // Given
        val state = readerState(
            player = player(),
            miniPlayer = null,
        )

        // When
        val session = mapper.mapReader(state).session

        // Then
        assertNull(session)
    }

    @Test
    fun `GIVEN listening switched off WHEN mapping the reader THEN it is not available`() {
        // Given
        val state = readerState(isAvailable = false)

        // When
        val mapped = mapper.mapReader(state)

        // Then
        assertEquals(
            ReaderListeningState(
                isAvailable = false,
                session = null,
                finishedChapter = null,
                playingChapter = null,
            ),
            mapped,
        )
    }

    @Test
    fun `GIVEN a chapter heard to its end with the next playing WHEN mapping the reader THEN has the finished one`() {
        // Given
        val state = readerState(
            finishOffer = ListeningFinishOfferUiModel(
                chapter = chapter(chapterNumber = 2),
                playingChapter = chapter(chapterNumber = 3),
            ),
        )

        // When
        val mapped = mapper.mapReader(state)

        // Then
        assertEquals(
            listOf(2, 3).map { chapterNumber ->
                ChapterLinkState(
                    bookId = "GEN",
                    chapterNumber = chapterNumber,
                )
            },
            listOf(mapped.finishedChapter, mapped.playingChapter),
        )
    }

    @Test
    fun `GIVEN each event of the reader WHEN mapping it THEN listens from the header or dismisses the offer`() {
        // Given
        val events = listOf(
            ReaderListeningEvent.Listen(
                bookId = BookId.EXO,
                chapterNumber = 5,
            ),
            ReaderListeningEvent.DismissFinished,
        )

        // When
        val mapped = events.map(mapper::mapReaderEvent)

        // Then
        assertEquals(
            listOf(
                ReadListeningUiEvent.OnListenClick(
                    chapter = ChapterLocationModel(
                        bookId = BookId.EXO,
                        chapterNumber = 5,
                    ),
                    source = ListeningEntrySource.HEADER,
                ),
                ReadListeningUiEvent.OnFinishOfferDismissClick,
            ),
            mapped,
        )
    }

    private fun chapter(chapterNumber: Int): ChapterLocationModel = ChapterLocationModel(
        bookId = BookId.GEN,
        chapterNumber = chapterNumber,
    )

    private fun dayProgress(currentIndex: Int): ListeningDayProgressUiModel = ListeningDayProgressUiModel(
        chapters = todayChapters,
        currentIndex = currentIndex,
    )

    private fun player(
        verseNumber: Int? = 4,
        verseText: String? = "A verse",
        spokenWord: ListeningWordTargetModel? = ListeningWordTargetModel.Verse(2..6),
        status: ListeningStatusModel = ListeningStatusModel.PLAYING,
        dayProgress: ListeningDayProgressUiModel? = dayProgress(currentIndex = 1),
        lockedChapter: ChapterLocationModel? = chapter(chapterNumber = 4),
    ): ListeningPlayerUiModel = ListeningPlayerUiModel(
        chapter = chapter(chapterNumber = 3),
        verseNumber = verseNumber,
        verseText = verseText,
        spokenWord = spokenWord,
        hasWordTimings = true,
        verseIndex = 3,
        verseCount = 24,
        status = status,
        progress = 0.5f,
        elapsed = 1.minutes + 5.seconds,
        remaining = 2.minutes + 10.seconds,
        total = 3.minutes + 15.seconds,
        bibleVersionId = "nvi-id",
        versionAbbreviation = "NVI",
        dayProgress = dayProgress,
        lockedChapter = lockedChapter,
    )

    private fun playerState(
        player: ListeningPlayerUiModel? = player(),
        previousChapter: ChapterLocationModel? = chapter(chapterNumber = 2),
        nextChapter: ChapterLocationModel? = ChapterLocationModel(
            bookId = BookId.EXO,
            chapterNumber = 1,
        ),
        sleepTimerOption: ListeningSleepTimerOption = ListeningSleepTimerOption.FIFTEEN_MINUTES,
        sleepTimerRemaining: Duration? = 14.minutes + 59.seconds,
        isAutoNextEnabled: Boolean = true,
        isWordHighlightEnabled: Boolean = false,
    ): ChapterListeningPlayerUiState = ChapterListeningPlayerUiState(
        player = player,
        previousChapter = previousChapter,
        nextChapter = nextChapter,
        speed = 1.25f,
        speedOptions = listOf(0.75f, 1.25f),
        sleepTimer = ListeningSleepTimerUiModel(
            selectedOption = sleepTimerOption,
            remaining = sleepTimerRemaining,
        ),
        isAutoNextEnabled = isAutoNextEnabled,
        isWordHighlightEnabled = isWordHighlightEnabled,
    )

    private fun readerState(
        isAvailable: Boolean = true,
        player: ListeningPlayerUiModel? = null,
        miniPlayer: ListeningPlayerUiModel? = null,
        finishOffer: ListeningFinishOfferUiModel? = null,
    ): ReadListeningUiState = ReadListeningUiState(
        isAvailable = isAvailable,
        speed = 1f,
        todayChapters = todayChapters,
        player = player,
        miniPlayer = miniPlayer,
        finishOffer = finishOffer,
        sidePanel = null,
    )
}
