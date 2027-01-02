package com.quare.bibleplanner.windows.bridge.screen.study

import com.quare.bibleplanner.core.chapterstudy.domain.model.ChapterStudyModel
import com.quare.bibleplanner.core.chapterstudy.domain.model.ChapterStudyQuotaModel
import com.quare.bibleplanner.core.chapterstudy.domain.model.CrossReferenceModel
import com.quare.bibleplanner.core.chapterstudy.domain.model.KeyVerseModel
import com.quare.bibleplanner.core.chapterstudy.domain.model.OutlineSectionModel
import com.quare.bibleplanner.core.connection.domain.model.ConnectionFailureCause
import com.quare.bibleplanner.core.daystudy.domain.model.ChapterSummaryModel
import com.quare.bibleplanner.core.daystudy.domain.model.DayStudyModel
import com.quare.bibleplanner.core.daystudy.domain.model.FactModel
import com.quare.bibleplanner.core.daystudy.domain.model.HistoricalContextModel
import com.quare.bibleplanner.core.daystudy.domain.model.QaModel
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.provider.platform.Platform
import com.quare.bibleplanner.feature.chapterstudy.presentation.model.ChapterStudyContentUiState
import com.quare.bibleplanner.feature.chapterstudy.presentation.model.ChapterStudyHeroUiModel
import com.quare.bibleplanner.feature.chapterstudy.presentation.model.ChapterStudyUiEvent
import com.quare.bibleplanner.feature.chapterstudy.presentation.model.ChapterStudyUiState
import com.quare.bibleplanner.feature.daystudy.presentation.model.DayStudyCardMode
import com.quare.bibleplanner.feature.daystudy.presentation.model.DayStudyCardQuotaUiModel
import com.quare.bibleplanner.feature.daystudy.presentation.model.DayStudyCardUiModel
import com.quare.bibleplanner.feature.daystudy.presentation.model.DayStudyGenerationError
import com.quare.bibleplanner.feature.daystudy.presentation.model.DayStudyGenerationUiModel
import com.quare.bibleplanner.feature.daystudy.presentation.model.DayStudyRouteUiAction
import com.quare.bibleplanner.feature.daystudy.presentation.model.DayStudyRouteUiEvent
import com.quare.bibleplanner.feature.daystudy.presentation.model.DayStudyRouteUiState
import com.quare.bibleplanner.feature.daystudy.presentation.model.DayStudyUiAction
import com.quare.bibleplanner.feature.daystudy.presentation.model.DayStudyUiEvent
import com.quare.bibleplanner.feature.daystudy.presentation.model.DayStudyUiState
import com.quare.bibleplanner.windows.bridge.screen.connection.ConnectionCause
import software.quare.loadable.Loadable
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

internal class StudyMapperTest {
    private val mapper = StudyMapper()
    private val dayStudy = DayStudyModel(
        passageLabel = "Genesis 1-3",
        overview = "An overview",
        chapterSummaries = listOf(
            ChapterSummaryModel(
                title = "Genesis 1",
                body = "The creation",
            ),
            ChapterSummaryModel(
                title = "Genesis 2",
                body = "The garden",
            ),
        ),
        takeaways = listOf("A takeaway", "Another takeaway"),
        context = HistoricalContextModel(
            body = "A context",
            facts = listOf(
                FactModel(
                    label = "Author",
                    value = "Moses",
                ),
            ),
        ),
        commonQuestions = listOf(
            QaModel(
                question = "A question",
                answer = "An answer",
            ),
        ),
    )
    private val firstSection = OutlineSectionModel(
        startVerse = 1,
        endVerse = 7,
        title = "The fall",
    )
    private val secondSection = OutlineSectionModel(
        startVerse = 8,
        endVerse = 24,
        title = "The consequences",
    )
    private val firstReference = CrossReferenceModel(
        bookId = BookId.EXO,
        chapterNumber = 2,
        startVerse = 1,
        endVerse = 3,
    )
    private val secondReference = CrossReferenceModel(
        bookId = BookId.REV,
        chapterNumber = 12,
        startVerse = 9,
        endVerse = 9,
    )
    private val chapterStudy = ChapterStudyModel(
        summary = "A summary",
        context = "A context",
        outline = listOf(firstSection, secondSection),
        peopleAndPlaces = listOf("Adam", "Eden"),
        keyVerse = KeyVerseModel(
            startVerse = 15,
            endVerse = 16,
            note = "The promise",
        ),
        crossReferences = listOf(firstReference, secondReference),
        reflectionQuestions = listOf("A question", "Another question"),
    )
    private val loadedChapter = ChapterStudyContentUiState.Loaded(
        study = chapterStudy,
        keyVerseText = "A verse",
        isReported = false,
    )

    @Test
    fun `GIVEN a card that loads WHEN mapping it THEN there is no offer`() {
        // Given
        val state = cardState(card = Loadable.Loading)

        // When
        val card = mapper.mapCard(state)

        // Then
        assertEquals(
            DayStudyCardState(
                offer = null,
                phase = null,
                isOpening = false,
            ),
            card,
        )
    }

    @Test
    fun `GIVEN a free user with a study to generate WHEN mapping the card THEN says how many are left`() {
        // Given
        val state = cardState(card = Loadable.Loaded(card(mode = DayStudyCardMode.GENERATE)))

        // When
        val offer = mapper.mapCard(state).offer

        // Then
        assertEquals(
            StudyOfferState(
                kind = StudyOfferKind.Generate,
                isPro = false,
                remainingFree = 2,
                freeLimit = 3,
            ),
            offer,
        )
    }

    @Test
    fun `GIVEN an existing study and a locked one WHEN mapping the card THEN each has its kind and no count`() {
        // Given
        val states = listOf(DayStudyCardMode.VIEW, DayStudyCardMode.LOCKED).map { mode ->
            cardState(card = Loadable.Loaded(card(mode = mode)))
        }

        // When
        val offers = states.map { state -> mapper.mapCard(state).offer }

        // Then
        assertEquals(
            listOf<StudyOfferState?>(
                StudyOfferState(
                    kind = StudyOfferKind.View,
                    isPro = false,
                    remainingFree = null,
                    freeLimit = 3,
                ),
                StudyOfferState(
                    kind = StudyOfferKind.Locked,
                    isPro = false,
                    remainingFree = null,
                    freeLimit = 3,
                ),
            ),
            offers,
        )
    }

    @Test
    fun `GIVEN a Pro user with a study to generate WHEN mapping the card THEN there is no count`() {
        // Given
        val state = cardState(
            card = Loadable.Loaded(
                card(
                    mode = DayStudyCardMode.GENERATE,
                    isPro = true,
                ),
            ),
        )

        // When
        val offer = mapper.mapCard(state).offer

        // Then
        assertEquals(StudyOfferKind.Generate, offer?.kind)
        assertEquals(true, offer?.isPro)
        assertNull(offer?.remainingFree)
    }

    @Test
    fun `GIVEN a card whose mode is not known WHEN mapping it THEN the offer says so without a count`() {
        // Given
        val state = cardState(card = Loadable.Loaded(card(mode = null)))

        // When
        val offer = mapper.mapCard(state).offer

        // Then
        assertEquals(StudyOfferKind.Unknown, offer?.kind)
        assertNull(offer?.remainingFree)
    }

    @Test
    fun `GIVEN a quota that loads WHEN mapping the card THEN the offer has no numbers`() {
        // Given
        val state = cardState(
            card = Loadable.Loaded(
                card(
                    mode = DayStudyCardMode.GENERATE,
                    quota = Loadable.Loading,
                ),
            ),
        )

        // When
        val offer = mapper.mapCard(state).offer

        // Then
        assertEquals(
            StudyOfferState(
                kind = StudyOfferKind.Generate,
                isPro = false,
                remainingFree = null,
                freeLimit = null,
            ),
            offer,
        )
    }

    @Test
    fun `GIVEN a study being generated and one that opens WHEN mapping the card THEN each says its own`() {
        // Given
        val states = listOf(
            cardState(generation = DayStudyGenerationUiModel(currentPhaseIndex = 0)),
            cardState(isOpeningStudy = true),
        )

        // When
        val (generating, opening) = states.map(mapper::mapCard)

        // Then
        assertEquals(0, generating.phase)
        assertEquals(false, generating.isOpening)
        assertNull(opening.phase)
        assertEquals(true, opening.isOpening)
    }

    @Test
    fun `GIVEN a click on the card WHEN mapping the event THEN becomes the one of the shared ViewModel`() {
        // Given
        val event = DayStudyCardEvent.Open

        // When
        val uiEvent = mapper.mapCardEventOrNull(event)

        // Then
        assertEquals<DayStudyUiEvent?>(DayStudyUiEvent.OnCardClick, uiEvent)
    }

    @Test
    fun `GIVEN a study seen on the page WHEN mapping the event THEN the shared ViewModel gets none`() {
        // Given
        val event = DayStudyCardEvent.Seen

        // When
        val uiEvent = mapper.mapCardEventOrNull(event)

        // Then
        assertNull(uiEvent)
    }

    @Test
    fun `GIVEN the actions the app is told of WHEN mapping them THEN each becomes its notice`() {
        // Given
        val actions = listOf(
            DayStudyUiAction.ShowOffline,
            DayStudyUiAction.ShowWaitForGenerations(count = 2),
        )

        // When
        val notices = actions.map(mapper::mapCardActionOrNull)

        // Then
        assertEquals(
            listOf<StudyNotice?>(
                StudyNotice.Offline,
                StudyNotice.Wait(count = 2),
            ),
            notices,
        )
    }

    @Test
    fun `GIVEN the actions that only navigate WHEN mapping them THEN there is no notice`() {
        // Given
        val actions = listOf(
            DayStudyUiAction.NavigateToStudy,
            DayStudyUiAction.NavigateToLoginWarning,
            DayStudyUiAction.NavigateToPaywall,
        )

        // When
        val notices = actions.mapNotNull(mapper::mapCardActionOrNull)

        // Then
        assertEquals(emptyList(), notices)
    }

    @Test
    fun `GIVEN a page that loads WHEN mapping it THEN everything is empty`() {
        // Given
        val state = dayStudyState()

        // When
        val page = mapper.mapDayStudy(state)

        // Then
        assertEquals(
            DayStudyState(
                passageLabel = null,
                offer = null,
                phase = null,
                failure = null,
                study = null,
                isOpening = false,
            ),
            page,
        )
    }

    @Test
    fun `GIVEN a page with an offer WHEN mapping it THEN has its passages and the offer of the card`() {
        // Given
        val state = dayStudyState(
            card = Loadable.Loaded(card(mode = DayStudyCardMode.GENERATE)),
            passageLabel = "Genesis 1-3",
            isOpeningStudy = true,
        )

        // When
        val page = mapper.mapDayStudy(state)

        // Then
        assertEquals(
            DayStudyState(
                passageLabel = "Genesis 1-3",
                offer = StudyOfferState(
                    kind = StudyOfferKind.Generate,
                    isPro = false,
                    remainingFree = 2,
                    freeLimit = 3,
                ),
                phase = null,
                failure = null,
                study = null,
                isOpening = true,
            ),
            page,
        )
    }

    @Test
    fun `GIVEN a study being generated WHEN mapping the page THEN has its phase`() {
        // Given
        val state = dayStudyState(generation = DayStudyGenerationUiModel(currentPhaseIndex = 0))

        // When
        val page = mapper.mapDayStudy(state)

        // Then
        assertEquals(0, page.phase)
    }

    @Test
    fun `GIVEN each error of the generation WHEN mapping the page THEN only the connection ones have a cause`() {
        // Given
        val states = listOf(
            DayStudyGenerationError.GENERIC,
            DayStudyGenerationError.OFFLINE,
        ).map { error -> dayStudyState(generationError = error) }

        // When
        val failures = states.map { state -> mapper.mapDayStudy(state).failure }

        // Then
        assertEquals(
            listOf<StudyFailureState?>(StudyFailureState(cause = null), StudyFailureState(ConnectionCause.Offline)),
            failures,
        )
    }

    @Test
    fun `GIVEN an open study WHEN mapping the page THEN has all of its content in order`() {
        // Given
        val state = dayStudyState(openStudy = dayStudy)

        // When
        val study = mapper.mapDayStudy(state).study

        // Then
        assertEquals(
            DayStudyContentState(
                overview = "An overview",
                chapters = listOf(
                    StudyEntryState(
                        title = "Genesis 1",
                        text = "The creation",
                    ),
                    StudyEntryState(
                        title = "Genesis 2",
                        text = "The garden",
                    ),
                ),
                takeaways = listOf("A takeaway", "Another takeaway"),
                context = "A context",
                facts = listOf(
                    StudyEntryState(
                        title = "Author",
                        text = "Moses",
                    ),
                ),
                questions = listOf(
                    StudyEntryState(
                        title = "A question",
                        text = "An answer",
                    ),
                ),
            ),
            study,
        )
    }

    @Test
    fun `GIVEN every event of the page WHEN mapping them THEN only going back has none`() {
        // Given
        val events = listOf(
            DayStudyEvent.Open,
            DayStudyEvent.Retry,
            DayStudyEvent.AskAi,
            DayStudyEvent.Back,
        )

        // When
        val uiEvents = events.map(mapper::mapDayStudyEventOrNull)

        // Then
        assertEquals(
            listOf(
                DayStudyRouteUiEvent.OnCardClick,
                DayStudyRouteUiEvent.OnRetryClick,
                DayStudyRouteUiEvent.OnAskAiClick,
                null,
            ),
            uiEvents,
        )
    }

    @Test
    fun `GIVEN every action of the page WHEN mapping them THEN each becomes its notice`() {
        // Given
        val actions = listOf(
            DayStudyRouteUiAction.ShowLimitReached,
            DayStudyRouteUiAction.ShowWaitForGenerations(count = 3),
        )

        // When
        val notices = actions.map(mapper::mapDayStudyAction)

        // Then
        assertEquals(listOf(StudyNotice.LimitReached, StudyNotice.Wait(count = 3)), notices)
    }

    @Test
    fun `GIVEN a chapter that loads WHEN mapping it THEN has only its chapter`() {
        // Given
        val state = chapterState(content = ChapterStudyContentUiState.Loading)

        // When
        val page = mapper.mapChapterStudy(state)

        // Then
        assertEquals(emptyChapterState(), page)
    }

    @Test
    fun `GIVEN a chapter not generated yet WHEN mapping it THEN has only an offer with the studies left`() {
        // Given
        val state = chapterState(content = notGenerated(quota = chapterQuota(remainingFree = 2)))

        // When
        val page = mapper.mapChapterStudy(state)

        // Then
        assertEquals(
            emptyChapterState().copy(
                offer = StudyOfferState(
                    kind = StudyOfferKind.Generate,
                    isPro = false,
                    remainingFree = 2,
                    freeLimit = 3,
                ),
            ),
            page,
        )
    }

    @Test
    fun `GIVEN a study that starts WHEN mapping the chapter THEN says it is starting`() {
        // Given
        val state = chapterState(
            content = notGenerated(
                quota = chapterQuota(),
                isStarting = true,
            ),
        )

        // When
        val page = mapper.mapChapterStudy(state)

        // Then
        assertEquals(true, page.isStarting)
    }

    @Test
    fun `GIVEN no free studies left WHEN mapping the chapter THEN the offer is locked`() {
        // Given
        val state = chapterState(content = notGenerated(quota = chapterQuota(remainingFree = 0)))

        // When
        val offer = mapper.mapChapterStudy(state).offer

        // Then
        assertEquals(StudyOfferKind.Locked, offer?.kind)
        assertEquals(3, offer?.freeLimit)
        assertNull(offer?.remainingFree)
    }

    @Test
    fun `GIVEN a Pro user and an unlocked chapter without studies left WHEN mapping THEN generates without a count`() {
        // Given
        val states = listOf(
            notGenerated(
                quota = chapterQuota(remainingFree = 0),
                isPro = true,
            ),
            notGenerated(
                quota = chapterQuota(
                    remainingFree = 0,
                    isUnlocked = true,
                ),
            ),
        ).map(::chapterState)

        // When
        val offers = states.map { state -> mapper.mapChapterStudy(state).offer }

        // Then
        assertEquals(
            listOf<StudyOfferState?>(
                StudyOfferState(
                    kind = StudyOfferKind.Generate,
                    isPro = true,
                    remainingFree = null,
                    freeLimit = 3,
                ),
                StudyOfferState(
                    kind = StudyOfferKind.Generate,
                    isPro = false,
                    remainingFree = null,
                    freeLimit = 3,
                ),
            ),
            offers,
        )
    }

    @Test
    fun `GIVEN a logged out user without a quota WHEN mapping the chapter THEN generates without numbers`() {
        // Given
        val state = chapterState(content = notGenerated(quota = null))

        // When
        val offer = mapper.mapChapterStudy(state).offer

        // Then
        assertEquals(
            StudyOfferState(
                kind = StudyOfferKind.Generate,
                isPro = false,
                remainingFree = null,
                freeLimit = null,
            ),
            offer,
        )
    }

    @Test
    fun `GIVEN a chapter being generated WHEN mapping it THEN has only its phase`() {
        // Given
        val state = chapterState(content = ChapterStudyContentUiState.Generating(currentPhaseIndex = 0))

        // When
        val page = mapper.mapChapterStudy(state)

        // Then
        assertEquals(emptyChapterState().copy(phase = 0), page)
    }

    @Test
    fun `GIVEN a failure online and one offline WHEN mapping the chapter THEN has only the error of each`() {
        // Given
        val states = listOf(null, ConnectionFailureCause.OFFLINE).map { cause ->
            chapterState(content = ChapterStudyContentUiState.Failed(cause = cause))
        }

        // When
        val pages = states.map(mapper::mapChapterStudy)

        // Then
        assertEquals(
            listOf(
                emptyChapterState().copy(failure = StudyFailureState(cause = null)),
                emptyChapterState().copy(failure = StudyFailureState(ConnectionCause.Offline)),
            ),
            pages,
        )
    }

    @Test
    fun `GIVEN a loaded study WHEN mapping the chapter THEN has only its content in order`() {
        // Given
        val state = chapterState(content = loadedChapter)

        // When
        val page = mapper.mapChapterStudy(state)

        // Then
        assertEquals(
            emptyChapterState().copy(
                study = ChapterStudyContentState(
                    summary = "A summary",
                    context = "A context",
                    outline = listOf(
                        OutlineSectionState(
                            startVerse = 1,
                            endVerse = 7,
                            title = "The fall",
                        ),
                        OutlineSectionState(
                            startVerse = 8,
                            endVerse = 24,
                            title = "The consequences",
                        ),
                    ),
                    peopleAndPlaces = listOf("Adam", "Eden"),
                    keyVerse = KeyVerseState(
                        startVerse = 15,
                        endVerse = 16,
                        note = "The promise",
                        text = "A verse",
                    ),
                    references = listOf(
                        StudyReferenceState(
                            bookId = "EXO",
                            chapterNumber = 2,
                            startVerse = 1,
                            endVerse = 3,
                        ),
                        StudyReferenceState(
                            bookId = "REV",
                            chapterNumber = 12,
                            startVerse = 9,
                            endVerse = 9,
                        ),
                    ),
                    questions = listOf("A question", "Another question"),
                ),
            ),
            page,
        )
    }

    @Test
    fun `GIVEN a key verse the version does not have WHEN mapping the chapter THEN keeps its note without a text`() {
        // Given
        val state = chapterState(content = loadedChapter.copy(keyVerseText = null))

        // When
        val keyVerse = mapper.mapChapterStudy(state).study?.keyVerse

        // Then
        assertEquals("The promise", keyVerse?.note)
        assertNull(keyVerse?.text)
    }

    @Test
    fun `GIVEN a study without a key verse WHEN mapping the chapter THEN there is none`() {
        // Given
        val state = chapterState(
            content = ChapterStudyContentUiState.Loaded(
                study = chapterStudy.copy(keyVerse = null),
                keyVerseText = null,
                isReported = false,
            ),
        )

        // When
        val study = mapper.mapChapterStudy(state).study

        // Then
        assertEquals("A summary", study?.summary)
        assertNull(study?.keyVerse)
    }

    @Test
    fun `GIVEN the chapter events without a lookup WHEN mapping them THEN only going back has none`() {
        // Given
        val events = listOf(
            ChapterStudyEvent.Generate,
            ChapterStudyEvent.Retry,
            ChapterStudyEvent.ShareKeyVerse,
            ChapterStudyEvent.Back,
        )

        // When
        val uiEvents = events.map { event ->
            mapper.mapChapterStudyEventOrNull(
                event = event,
                state = chapterState(content = loadedChapter),
            )
        }

        // Then
        assertEquals(
            listOf(
                ChapterStudyUiEvent.OnGenerateClick,
                ChapterStudyUiEvent.OnRetryClick,
                ChapterStudyUiEvent.OnShareKeyVerseClick,
                null,
            ),
            uiEvents,
        )
    }

    @Test
    fun `GIVEN a loaded study WHEN opening its sections and references THEN each sends the one at its place`() {
        // Given
        val events = listOf(
            ChapterStudyEvent.OpenSection(index = 0),
            ChapterStudyEvent.OpenSection(index = 1),
            ChapterStudyEvent.OpenReference(index = 0),
            ChapterStudyEvent.OpenReference(index = 1),
        )

        // When
        val uiEvents = events.map { event ->
            mapper.mapChapterStudyEventOrNull(
                event = event,
                state = chapterState(content = loadedChapter),
            )
        }

        // Then
        assertEquals(
            listOf<ChapterStudyUiEvent?>(
                ChapterStudyUiEvent.OnOutlineSectionClick(firstSection),
                ChapterStudyUiEvent.OnOutlineSectionClick(secondSection),
                ChapterStudyUiEvent.OnCrossReferenceClick(firstReference),
                ChapterStudyUiEvent.OnCrossReferenceClick(secondReference),
            ),
            uiEvents,
        )
    }

    @Test
    fun `GIVEN places the study does not have WHEN opening them THEN there is no event`() {
        // Given
        val events = listOf(-1, 2).flatMap(::openEvents)

        // When
        val uiEvents = events.mapNotNull { event ->
            mapper.mapChapterStudyEventOrNull(
                event = event,
                state = chapterState(content = loadedChapter),
            )
        }

        // Then
        assertEquals(emptyList(), uiEvents)
    }

    @Test
    fun `GIVEN contents without a study WHEN opening a section and a reference THEN there is no event`() {
        // Given
        val states = listOf(
            ChapterStudyContentUiState.Loading,
            notGenerated(quota = chapterQuota()),
            ChapterStudyContentUiState.Generating(currentPhaseIndex = 0),
            ChapterStudyContentUiState.Failed(cause = null),
        ).map(::chapterState)

        // When
        val uiEvents = states.flatMap { state ->
            openEvents(index = 0).mapNotNull { event ->
                mapper.mapChapterStudyEventOrNull(
                    event = event,
                    state = state,
                )
            }
        }

        // Then
        assertEquals(emptyList(), uiEvents)
    }

    @Test
    fun `GIVEN every content of the chapter WHEN asking the AI THEN each sends the click`() {
        // Given
        val states = listOf(
            ChapterStudyContentUiState.Loading,
            notGenerated(quota = chapterQuota()),
            ChapterStudyContentUiState.Generating(currentPhaseIndex = 0),
            ChapterStudyContentUiState.Failed(cause = null),
            loadedChapter,
        ).map(::chapterState)

        // When
        val uiEvents = states.map { state ->
            mapper.mapChapterStudyEventOrNull(
                event = ChapterStudyEvent.AskAi,
                state = state,
            )
        }

        // Then
        assertEquals(states.map { ChapterStudyUiEvent.OnAskAiClick }, uiEvents)
    }

    @Test
    fun `GIVEN each connection failure of the generation WHEN mapping the page THEN names its cause`() {
        // Given
        val states = listOf(
            DayStudyGenerationError.SERVER,
            DayStudyGenerationError.UNCONFIRMED,
            DayStudyGenerationError.SLOW_NETWORK,
            DayStudyGenerationError.CAPTIVE_PORTAL,
            DayStudyGenerationError.WRONG_CLOCK,
        ).map { error -> dayStudyState(generationError = error) }

        // When
        val failures = states.map { state -> mapper.mapDayStudy(state).failure }

        // Then
        assertEquals(
            listOf<StudyFailureState?>(
                StudyFailureState(ConnectionCause.Server),
                StudyFailureState(ConnectionCause.Unconfirmed),
                StudyFailureState(ConnectionCause.SlowNetwork),
                StudyFailureState(ConnectionCause.CaptivePortal),
                StudyFailureState(ConnectionCause.WrongClock),
            ),
            failures,
        )
    }

    @Test
    fun `GIVEN a chapter study each connection cause failed WHEN mapping it THEN names the cause`() {
        // Given
        val states = ConnectionFailureCause.entries.map { cause ->
            chapterState(content = ChapterStudyContentUiState.Failed(cause = cause))
        }

        // When
        val failures = states.map { state -> mapper.mapChapterStudy(state).failure }

        // Then
        assertEquals(
            listOf<StudyFailureState?>(
                StudyFailureState(ConnectionCause.Server),
                StudyFailureState(ConnectionCause.Offline),
                StudyFailureState(ConnectionCause.Unconfirmed),
                StudyFailureState(ConnectionCause.SlowNetwork),
                StudyFailureState(ConnectionCause.CaptivePortal),
                StudyFailureState(ConnectionCause.WrongClock),
            ),
            failures,
        )
    }

    private fun openEvents(index: Int): List<ChapterStudyEvent> = listOf(
        ChapterStudyEvent.OpenSection(index = index),
        ChapterStudyEvent.OpenReference(index = index),
    )

    private fun card(
        mode: DayStudyCardMode?,
        isPro: Boolean = false,
        quota: Loadable<DayStudyCardQuotaUiModel> = Loadable.Loaded(
            DayStudyCardQuotaUiModel(
                remainingFree = 2,
                freeLimit = 3,
            ),
        ),
    ): DayStudyCardUiModel = DayStudyCardUiModel(
        mode = mode,
        quota = quota,
        isPro = isPro,
        isRewardedUnlockOffered = false,
        rewardedRemainingToday = 0,
    )

    private fun cardState(
        card: Loadable<DayStudyCardUiModel> = Loadable.Loading,
        generation: DayStudyGenerationUiModel? = null,
        isOpeningStudy: Boolean = false,
    ): DayStudyUiState = DayStudyUiState(
        card = card,
        generation = generation,
        isOpeningStudy = isOpeningStudy,
    )

    private fun dayStudyState(
        card: Loadable<DayStudyCardUiModel> = Loadable.Loading,
        generation: DayStudyGenerationUiModel? = null,
        generationError: DayStudyGenerationError? = null,
        openStudy: DayStudyModel? = null,
        isOpeningStudy: Boolean = false,
        passageLabel: String? = null,
    ): DayStudyRouteUiState = DayStudyRouteUiState(
        card = card,
        generation = generation,
        generationError = generationError,
        openStudy = openStudy,
        isOpeningStudy = isOpeningStudy,
        passageLabel = passageLabel,
        platform = Platform.Desktop.Windows,
        reportedTabs = emptySet(),
    )

    private fun chapterQuota(
        remainingFree: Int = 2,
        isUnlocked: Boolean = false,
    ): ChapterStudyQuotaModel = ChapterStudyQuotaModel(
        freeLimit = 3,
        remainingFree = remainingFree,
        isUnlocked = isUnlocked,
        rewardedRemainingToday = 0,
    )

    private fun notGenerated(
        quota: ChapterStudyQuotaModel?,
        isPro: Boolean = false,
        isStarting: Boolean = false,
    ): ChapterStudyContentUiState = ChapterStudyContentUiState.NotGenerated(
        hero = ChapterStudyHeroUiModel(
            isPro = isPro,
            quota = quota,
            isRewardedUnlockOffered = false,
        ),
        isStarting = isStarting,
    )

    private fun chapterState(content: ChapterStudyContentUiState): ChapterStudyUiState = ChapterStudyUiState(
        bookId = BookId.GEN,
        chapterNumber = 3,
        chapterLabel = null,
        platform = Platform.Desktop.Windows,
        content = content,
    )

    private fun emptyChapterState(): ChapterStudyState = ChapterStudyState(
        bookId = "GEN",
        chapterNumber = 3,
        offer = null,
        isStarting = false,
        phase = null,
        failure = null,
        study = null,
    )
}
