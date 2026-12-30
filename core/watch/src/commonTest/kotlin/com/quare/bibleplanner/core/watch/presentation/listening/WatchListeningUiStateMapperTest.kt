package com.quare.bibleplanner.core.watch.presentation.listening

import com.quare.bibleplanner.core.chapterlistening.domain.model.ChapterListeningBlockReason
import com.quare.bibleplanner.core.chapterlistening.domain.model.ChapterListeningSettingsModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.ChapterListeningStateModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.ListeningSegmentModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.ListeningSessionModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.ListeningSleepTimerModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.ListeningSleepTimerOption
import com.quare.bibleplanner.core.chapterlistening.domain.model.ListeningStatusModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.ListeningWordModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.ListeningWordTargetModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.listeningSpeedOptions
import com.quare.bibleplanner.core.chapterlistening.domain.usecase.GetListeningTimeUseCase
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.model.book.ChapterLocationModel
import com.quare.bibleplanner.core.plan.data.mapper.ChaptersRangeMapper
import com.quare.bibleplanner.core.watch.domain.model.WatchAudioDeviceModel
import com.quare.bibleplanner.core.watch.fake.SESSION_VERSION_ID
import com.quare.bibleplanner.core.watch.fake.chapterLocation
import com.quare.bibleplanner.core.watch.fake.chaptersPassage
import com.quare.bibleplanner.core.watch.fake.dayLocation
import com.quare.bibleplanner.core.watch.fake.headphones
import com.quare.bibleplanner.core.watch.fake.listeningSession
import com.quare.bibleplanner.core.watch.fake.listeningState
import com.quare.bibleplanner.core.watch.fake.listeningVerses
import com.quare.bibleplanner.core.watch.fake.planDay
import com.quare.bibleplanner.core.watch.fake.storedBook
import com.quare.bibleplanner.core.watch.fake.wholeBookPassage
import com.quare.bibleplanner.core.watch.fake.wholeChapterSegment
import com.quare.bibleplanner.core.watch.presentation.day.WatchDayPassagesMapper
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

/** The day is read as Genesis 1, which is read already, Genesis 2 and the whole book of Jonah, with four chapters. */
internal class WatchListeningUiStateMapperTest {
    private val genesis1 = chapterLocation(
        bookId = BookId.GEN,
        chapterNumber = 1,
    )
    private val genesis2 = chapterLocation(
        bookId = BookId.GEN,
        chapterNumber = 2,
    )
    private val started = WatchListeningRequest.Started(genesis2)
    private val listeningDay = WatchListeningDayMapper(WatchDayPassagesMapper(ChaptersRangeMapper())).map(
        location = dayLocation(
            weekNumber = 1,
            dayNumber = 1,
        ),
        planDay = planDay(
            number = 1,
            passages = listOf(
                chaptersPassage(
                    bookId = BookId.GEN,
                    chapterNumbers = 1..2,
                ),
                wholeBookPassage(BookId.JON),
            ),
        ),
        books = listOf(
            storedBook(
                bookId = BookId.GEN,
                chapterCount = 2,
                readChapters = setOf(1),
            ),
            storedBook(
                bookId = BookId.JON,
                chapterCount = 4,
                readChapters = emptySet(),
            ),
        ),
    )
    private val mapper = WatchListeningUiStateMapper(
        getListeningChapterTitle = { chapter -> "${chapter.bookId} ${chapter.chapterNumber}" },
        getListeningTime = GetListeningTimeUseCase(),
    )

    @Test
    fun `GIVEN a day still loading WHEN mapping THEN shows it loading`() = runTest {
        // Given
        val request = WatchListeningRequest.Loading

        // When
        val uiState = map(request = request)

        // Then
        assertEquals(WatchListeningUiState.Loading, uiState)
    }

    @Test
    fun `GIVEN a watch that offers its speaker WHEN there is no output THEN offers it`() = runTest {
        // Given
        val isSpeakerOffered = true

        // When
        val uiState = map(
            request = WatchListeningRequest.WaitingForOutput,
            isOutputReady = false,
            isSpeakerOffered = isSpeakerOffered,
        )

        // Then
        assertEquals(WatchListeningUiState.NoOutput(isSpeakerOffered = true), uiState)
    }

    @Test
    fun `GIVEN a watch that does not offer its speaker WHEN there is no output THEN asks only for headphones`() =
        runTest {
            // Given
            val isSpeakerOffered = false

            // When
            val uiState = map(
                request = WatchListeningRequest.WaitingForOutput,
                isOutputReady = false,
                isSpeakerOffered = isSpeakerOffered,
            )

            // Then
            assertEquals(WatchListeningUiState.NoOutput(isSpeakerOffered = false), uiState)
        }

    @Test
    fun `GIVEN a chapter being asked to the server WHEN mapping THEN shows it being prepared`() = runTest {
        // Given
        val request = WatchListeningRequest.Requesting(genesis2)

        // When
        val uiState = map(request = request)

        // Then
        assertEquals(WatchListeningUiState.Preparing("GEN 2"), uiState)
    }

    @Test
    fun `GIVEN a chapter the player did not load yet WHEN mapping THEN shows it being prepared`() = runTest {
        // Given
        val session = listeningSession(
            chapter = genesis2,
            status = ListeningStatusModel.PREPARING,
            verses = emptyList(),
        )

        // When
        val uiStates = listOf(null, session).map { loadingSession -> map(session = loadingSession) }

        // Then
        assertEquals(
            List(2) { WatchListeningUiState.Preparing("GEN 2") },
            uiStates,
        )
    }

    @Test
    fun `GIVEN a chapter the server blocks WHEN mapping each reason THEN tells them apart`() = runTest {
        // Given
        val reasons = listOf(
            ChapterListeningBlockReason.DAILY_LIMIT_REACHED,
            ChapterListeningBlockReason.PRO_ONLY,
            ChapterListeningBlockReason.VERSION_NOT_ENABLED,
            ChapterListeningBlockReason.NARRATION_SWITCHED_OFF,
            ChapterListeningBlockReason.NOT_SIGNED_IN,
        )

        // When
        val uiStates = reasons.map { reason -> map(request = WatchListeningRequest.Blocked(reason)) }

        // Then
        assertEquals(
            listOf(
                WatchListeningUiState.LimitReached(isFreeChapterUsed = true),
                WatchListeningUiState.LimitReached(isFreeChapterUsed = false),
                WatchListeningUiState.Unavailable(
                    reason = WatchListeningUnavailableReason.VERSION_NOT_NARRATED,
                    versionId = SELECTED_VERSION_ID,
                ),
                WatchListeningUiState.Unavailable(
                    reason = WatchListeningUnavailableReason.AUDIO_UNAVAILABLE,
                    versionId = SELECTED_VERSION_ID,
                ),
                WatchListeningUiState.Unavailable(
                    reason = WatchListeningUnavailableReason.AUDIO_UNAVAILABLE,
                    versionId = SELECTED_VERSION_ID,
                ),
            ),
            uiStates,
        )
    }

    @Test
    fun `GIVEN a player that cannot go on WHEN mapping each status THEN shows its reason`() = runTest {
        // Given
        val statuses = listOf(
            ListeningStatusModel.NEEDS_CONNECTION,
            ListeningStatusModel.VERSION_UNAVAILABLE,
            ListeningStatusModel.NARRATION_PAUSED,
            ListeningStatusModel.AUDIO_UNAVAILABLE,
            ListeningStatusModel.NEEDS_SIGN_IN,
        )

        // When
        val uiStates = statuses.map { status -> map(session = genesis2Session(status)) }

        // Then
        assertEquals(
            listOf(
                WatchListeningUnavailableReason.NO_CONNECTION,
                WatchListeningUnavailableReason.VERSION_NOT_NARRATED,
                WatchListeningUnavailableReason.NARRATION_PAUSED,
                WatchListeningUnavailableReason.AUDIO_UNAVAILABLE,
                WatchListeningUnavailableReason.AUDIO_UNAVAILABLE,
            ).map { reason ->
                WatchListeningUiState.Unavailable(
                    reason = reason,
                    versionId = SESSION_VERSION_ID,
                )
            },
            uiStates,
        )
    }

    @Test
    fun `GIVEN a player at the limit of the day WHEN mapping THEN shows the free chapter was used`() = runTest {
        // Given
        val statuses = listOf(ListeningStatusModel.LIMIT_REACHED, ListeningStatusModel.NEXT_LOCKED)

        // When
        val uiStates = statuses.map { status -> map(session = genesis2Session(status)) }

        // Then
        assertEquals(
            List(2) { WatchListeningUiState.LimitReached(isFreeChapterUsed = true) },
            uiStates,
        )
    }

    @Test
    fun `GIVEN a chapter playing WHEN mapping THEN shows its verse and the controls`() = runTest {
        // Given
        val session = genesis2Session(ListeningStatusModel.PLAYING).copy(verseIndex = 1)
        val listeningState = listeningState(
            session = session,
            speed = 1.5f,
            sleepTimer = ListeningSleepTimerModel.Countdown(
                option = ListeningSleepTimerOption.FIFTEEN_MINUTES,
                remaining = 4.minutes,
            ),
        )

        // When
        val uiState = map(listeningState = listeningState)

        // Then
        assertEquals(
            WatchListeningUiState.Player(
                title = "GEN 2",
                verseNumber = 2,
                lastVerseNumber = 3,
                verseText = "Verse 2",
                readRange = null,
                isPlaying = true,
                remainingMinutes = 2,
                progress = 0.33f,
                nextTitle = null,
                outputDevice = null,
                settings = ChapterListeningSettingsModel(
                    speed = 1.5f,
                    isAutoNextEnabled = true,
                    isWordHighlightEnabled = true,
                ),
                sleepTimer = ListeningSleepTimerOption.FIFTEEN_MINUTES,
            ),
            uiState,
        )
    }

    @Test
    fun `GIVEN part of a chapter playing WHEN mapping THEN counts the verses by their numbers`() = runTest {
        // Given
        val session = genesis2Session(ListeningStatusModel.PLAYING).copy(verses = listeningVerses(count = 9).drop(4))

        // When
        val player = mapPlayer(listeningState(session))

        // Then
        assertEquals(5, player.verseNumber)
        assertEquals(9, player.lastVerseNumber)
    }

    @Test
    fun `GIVEN a paused chapter WHEN mapping THEN shows the player paused`() = runTest {
        // Given
        val statuses = listOf(ListeningStatusModel.PAUSED, ListeningStatusModel.INTERRUPTED)

        // When
        val players = statuses.map { status -> mapPlayer(listeningState(genesis2Session(status))) }

        // Then
        assertEquals(
            listOf(false, false),
            players.map(WatchListeningUiState.Player::isPlaying),
        )
    }

    @Test
    fun `GIVEN a word of the verse being read WHEN mapping THEN shows its range`() = runTest {
        // Given
        val session = sessionReading(
            word = ListeningWordTargetModel.Verse(6..6),
            wordIndex = 0,
        )

        // When
        val player = mapPlayer(listeningState(session))

        // Then
        assertEquals(6..6, player.readRange)
    }

    @Test
    fun `GIVEN a word outside the verse being read WHEN mapping THEN highlights nothing`() = runTest {
        // Given
        val words = listOf(
            ListeningWordTargetModel.ChapterBook,
            ListeningWordTargetModel.ChapterNumber,
            ListeningWordTargetModel.Heading(0..3),
        )

        // When
        val players = words.map { word ->
            mapPlayer(
                listeningState(
                    sessionReading(
                        word = word,
                        wordIndex = 0,
                    ),
                ),
            )
        }

        // Then
        assertEquals(
            List(3) { null },
            players.map(WatchListeningUiState.Player::readRange),
        )
    }

    @Test
    fun `GIVEN no word being read WHEN mapping THEN highlights nothing`() = runTest {
        // Given
        val session = sessionReading(
            word = ListeningWordTargetModel.Verse(6..6),
            wordIndex = null,
        )

        // When
        val player = mapPlayer(listeningState(session))

        // Then
        assertNull(player.readRange)
    }

    @Test
    fun `GIVEN two minutes and a second left WHEN mapping THEN rounds up to three minutes`() = runTest {
        // Given
        val session = genesis2Session(ListeningStatusModel.PLAYING).copy(
            verses = listeningVerses(
                count = 1,
                verseDuration = 121.seconds,
            ),
        )

        // When
        val player = mapPlayer(listeningState(session))

        // Then
        assertEquals(3, player.remainingMinutes)
    }

    @Test
    fun `GIVEN exactly two minutes left WHEN mapping THEN shows two minutes`() = runTest {
        // Given
        val session = genesis2Session(ListeningStatusModel.PLAYING).copy(verseIndex = 1)

        // When
        val player = mapPlayer(listeningState(session))

        // Then
        assertEquals(2, player.remainingMinutes)
    }

    @Test
    fun `GIVEN a chapter at its very end WHEN mapping THEN still shows one minute`() = runTest {
        // Given
        val session = genesis2Session(ListeningStatusModel.PLAYING).copy(
            verseIndex = 2,
            verseProgress = 1f,
        )

        // When
        val player = mapPlayer(listeningState(session))

        // Then
        assertEquals(1, player.remainingMinutes)
    }

    @Test
    fun `GIVEN four minutes left WHEN playing twice as fast THEN shows two minutes`() = runTest {
        // Given
        val listeningState = listeningState(
            session = genesis2Session(ListeningStatusModel.PLAYING).copy(verses = listeningVerses(count = 4)),
            speed = 2f,
        )

        // When
        val player = mapPlayer(listeningState)

        // Then
        assertEquals(2, player.remainingMinutes)
    }

    @Test
    fun `GIVEN three quarters of a chapter heard WHEN mapping THEN shows that progress`() = runTest {
        // Given
        val session = genesis2Session(ListeningStatusModel.PLAYING).copy(
            verses = listeningVerses(count = 2),
            verseIndex = 1,
            verseProgress = 0.5f,
        )

        // When
        val player = mapPlayer(listeningState(session))

        // Then
        assertEquals(0.75f, player.progress)
    }

    @Test
    fun `GIVEN half of a chapter heard WHEN playing it at each speed THEN shows the same progress`() = runTest {
        // Given
        val session = genesis2Session(ListeningStatusModel.PLAYING).copy(
            verses = listeningVerses(
                count = 2,
                verseDuration = 50.seconds,
            ),
            verseIndex = 1,
        )

        // When
        val progressBySpeed = listeningSpeedOptions.associateWith { speed ->
            mapPlayer(
                listeningState(
                    session = session,
                    speed = speed,
                ),
            ).progress
        }

        // Then
        assertEquals(listeningSpeedOptions.associateWith { 0.5f }, progressBySpeed)
    }

    @Test
    fun `GIVEN a chapter of a hundred equal verses WHEN each one starts THEN the progress is one hundredth more`() =
        runTest {
            // Given
            val session = genesis2Session(ListeningStatusModel.PLAYING).copy(verses = listeningVerses(count = 100))

            // When
            val progress = (0..99).map { index ->
                mapPlayer(listeningState(session.copy(verseIndex = index))).progress
            }

            // Then
            assertEquals((0..99).map { hundredths -> hundredths / 100f }, progress)
        }

    @Test
    fun `GIVEN two moments of the same hundredth WHEN mapping THEN the screen stays the same`() = runTest {
        // Given
        val session = genesis2Session(ListeningStatusModel.PLAYING).copy(verses = listeningVerses(count = 1))

        // When
        val (earlier, later) = listOf(0.501f, 0.504f).map { verseProgress ->
            mapPlayer(listeningState(session.copy(verseProgress = verseProgress)))
        }

        // Then
        assertEquals(0.5f, earlier.progress)
        assertEquals(earlier, later)
    }

    @Test
    fun `GIVEN a chapter heard to its last word WHEN mapping at each speed THEN shows it whole`() = runTest {
        // Given
        val session = genesis2Session(ListeningStatusModel.PLAYING).copy(
            verseIndex = 2,
            verseProgress = 1f,
        )

        // When
        val progress = listeningSpeedOptions.map { speed ->
            mapPlayer(
                listeningState(
                    session = session,
                    speed = speed,
                ),
            ).progress
        }

        // Then
        assertEquals(listeningSpeedOptions.map { 1f }, progress)
    }

    @Test
    fun `GIVEN a chapter with no length WHEN mapping THEN shows no progress`() = runTest {
        // Given
        val session = genesis2Session(ListeningStatusModel.PLAYING).copy(
            verses = listeningVerses(
                count = 3,
                verseDuration = Duration.ZERO,
            ),
            verseIndex = 1,
        )

        // When
        val player = mapPlayer(listeningState(session))

        // Then
        assertEquals(0f, player.progress)
    }

    @Test
    fun `GIVEN the reading of the day WHEN a chapter in the middle plays THEN names the next one`() = runTest {
        // Given
        val session = daySession(genesis2)

        // When
        val player = mapPlayer(listeningState(session))

        // Then
        assertEquals("JON 1", player.nextTitle)
    }

    @Test
    fun `GIVEN the reading of the day WHEN its last chapter plays THEN there is no next one`() = runTest {
        // Given
        val session = daySession(jonah(4))

        // When
        val player = mapPlayer(listeningState(session))

        // Then
        assertNull(player.nextTitle)
    }

    @Test
    fun `GIVEN a chapter the day reads in two parts WHEN each one plays THEN names what comes after it`() = runTest {
        // Given
        val parts = listOf(1..10, 11..25).map { verses ->
            ListeningSegmentModel(
                chapter = genesis2,
                startVerse = verses.first,
                endVerse = verses.last,
            )
        }
        val day = listeningDay.listeningDay.copy(segments = parts + wholeChapterSegment(jonah(1)))

        // When
        val nextTitles = parts.map { part ->
            mapPlayer(
                listeningState(
                    daySession(genesis2).copy(
                        day = day,
                        segment = part,
                    ),
                ),
            ).nextTitle
        }

        // Then
        assertEquals(listOf<String?>("GEN 2", "JON 1"), nextTitles)
    }

    @Test
    fun `GIVEN a chapter opened by itself WHEN it plays THEN there is no next one`() = runTest {
        // Given
        val session = genesis2Session(ListeningStatusModel.PLAYING)

        // When
        val player = mapPlayer(listeningState(session))

        // Then
        assertNull(player.nextTitle)
    }

    @Test
    fun `GIVEN a part of a chapter the day does not read WHEN it plays THEN there is no next one`() = runTest {
        // Given
        val session = daySession(genesis2).copy(
            segment = ListeningSegmentModel(
                chapter = genesis2,
                startVerse = 1,
                endVerse = 10,
            ),
        )

        // When
        val player = mapPlayer(listeningState(session))

        // Then
        assertNull(player.nextTitle)
    }

    @Test
    fun `GIVEN a device the system names WHEN a chapter plays THEN shows where the sound comes out`() = runTest {
        // Given
        val device = headphones

        // When
        val uiState = map(
            listeningState = listeningState(genesis2Session(ListeningStatusModel.PLAYING)),
            outputDevice = device,
        )

        // Then
        assertEquals(headphones, assertIs<WatchListeningUiState.Player>(uiState).outputDevice)
    }

    @Test
    fun `GIVEN a paused chapter WHEN the output goes away THEN asks for one again`() = runTest {
        // Given
        val session = genesis2Session(ListeningStatusModel.PAUSED)

        // When
        val uiState = map(
            session = session,
            isOutputReady = false,
        )

        // Then
        assertEquals(WatchListeningUiState.NoOutput(isSpeakerOffered = true), uiState)
    }

    @Test
    fun `GIVEN a chapter playing WHEN the output goes away THEN keeps the player`() = runTest {
        // Given
        val session = genesis2Session(ListeningStatusModel.PLAYING)

        // When
        val uiState = map(
            session = session,
            isOutputReady = false,
        )

        // Then
        assertIs<WatchListeningUiState.Player>(uiState)
    }

    @Test
    fun `GIVEN an unread chapter that ended with nothing after it WHEN mapping THEN offers to mark it`() = runTest {
        // Given
        val session = finishedSession(genesis2)

        // When
        val uiState = map(session = session)

        // Then
        assertEquals(
            WatchListeningUiState.Finished(
                title = "GEN 2",
                nextTitle = null,
                canMarkAsRead = true,
            ),
            uiState,
        )
    }

    @Test
    fun `GIVEN a chapter that ended WHEN the next one is already playing THEN shows both titles`() = runTest {
        // Given
        val session = listeningSession(
            chapter = jonah(1),
            status = ListeningStatusModel.PLAYING,
            finishedChapter = genesis2,
        )

        // When
        val uiState = map(session = session)

        // Then
        assertEquals(
            WatchListeningUiState.Finished(
                title = "GEN 2",
                nextTitle = "JON 1",
                canMarkAsRead = true,
            ),
            uiState,
        )
    }

    @Test
    fun `GIVEN a chapter that ended WHEN the next one could not load THEN does not say it is playing`() = runTest {
        // Given
        val session = listeningSession(
            chapter = jonah(1),
            status = ListeningStatusModel.NEEDS_CONNECTION,
            finishedChapter = genesis2,
        )

        // When
        val uiState = map(session = session)

        // Then
        assertNull(assertIs<WatchListeningUiState.Finished>(uiState).nextTitle)
    }

    @Test
    fun `GIVEN a chapter already read WHEN it ends THEN does not offer to mark it`() = runTest {
        // Given
        val session = finishedSession(genesis1)

        // When
        val uiState = map(session = session)

        // Then
        assertEquals(false, assertIs<WatchListeningUiState.Finished>(uiState).canMarkAsRead)
    }

    @Test
    fun `GIVEN a row that is a whole book WHEN each chapter ends THEN offers to mark it only after the last`() =
        runTest {
            // Given
            val sessions = (1..4).map { number -> finishedSession(jonah(number)) }

            // When
            val uiStates = sessions.map { session -> map(session = session) }

            // Then
            assertEquals(
                listOf(false, false, false, true),
                uiStates.map { uiState -> assertIs<WatchListeningUiState.Finished>(uiState).canMarkAsRead },
            )
        }

    @Test
    fun `GIVEN a chapter that ended WHEN the headphones are taken off THEN still offers to mark it`() = runTest {
        // Given
        val session = finishedSession(genesis2)

        // When
        val uiState = map(
            session = session,
            isOutputReady = false,
        )

        // Then
        assertEquals(true, assertIs<WatchListeningUiState.Finished>(uiState).canMarkAsRead)
    }

    private fun jonah(chapterNumber: Int): ChapterLocationModel = chapterLocation(
        bookId = BookId.JON,
        chapterNumber = chapterNumber,
    )

    private fun genesis2Session(status: ListeningStatusModel): ListeningSessionModel = listeningSession(
        chapter = genesis2,
        status = status,
    )

    private fun daySession(chapter: ChapterLocationModel): ListeningSessionModel = listeningSession(
        chapter = chapter,
        status = ListeningStatusModel.PLAYING,
        day = listeningDay.listeningDay,
    )

    private fun finishedSession(chapter: ChapterLocationModel): ListeningSessionModel = listeningSession(
        chapter = chapter,
        status = ListeningStatusModel.FINISHED,
        finishedChapter = chapter,
    )

    private fun sessionReading(
        word: ListeningWordTargetModel,
        wordIndex: Int?,
    ): ListeningSessionModel = genesis2Session(ListeningStatusModel.PLAYING).copy(
        verses = listeningVerses(count = 1).map { verse ->
            verse.copy(
                words = listOf(
                    ListeningWordModel(
                        target = word,
                        start = verse.start,
                        end = verse.end,
                    ),
                ),
            )
        },
        wordIndex = wordIndex,
    )

    private suspend fun mapPlayer(listeningState: ChapterListeningStateModel): WatchListeningUiState.Player =
        assertIs<WatchListeningUiState.Player>(map(listeningState = listeningState))

    private suspend fun map(
        session: ListeningSessionModel?,
        isOutputReady: Boolean = true,
    ): WatchListeningUiState = map(
        listeningState = listeningState(session),
        isOutputReady = isOutputReady,
    )

    private suspend fun map(
        request: WatchListeningRequest = started,
        listeningState: ChapterListeningStateModel = listeningState(session = null),
        isOutputReady: Boolean = true,
        isSpeakerOffered: Boolean = true,
        outputDevice: WatchAudioDeviceModel? = null,
    ): WatchListeningUiState = mapper.map(
        request = request,
        listeningState = listeningState,
        listeningDay = listeningDay,
        versionId = SELECTED_VERSION_ID,
        isOutputReady = isOutputReady,
        isSpeakerOffered = isSpeakerOffered,
        outputDevice = outputDevice,
    )

    private companion object {
        const val SELECTED_VERSION_ID = "selected_version"
    }
}
