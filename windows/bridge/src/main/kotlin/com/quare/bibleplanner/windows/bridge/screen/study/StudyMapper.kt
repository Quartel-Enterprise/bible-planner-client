package com.quare.bibleplanner.windows.bridge.screen.study

import com.quare.bibleplanner.core.chapterstudy.domain.model.ChapterStudyModel
import com.quare.bibleplanner.core.connection.domain.model.ConnectionFailureCause
import com.quare.bibleplanner.core.daystudy.domain.model.DayStudyModel
import com.quare.bibleplanner.feature.chapterstudy.presentation.model.ChapterStudyContentUiState
import com.quare.bibleplanner.feature.chapterstudy.presentation.model.ChapterStudyHeroUiModel
import com.quare.bibleplanner.feature.chapterstudy.presentation.model.ChapterStudyUiEvent
import com.quare.bibleplanner.feature.chapterstudy.presentation.model.ChapterStudyUiState
import com.quare.bibleplanner.feature.daystudy.presentation.model.DayStudyCardMode
import com.quare.bibleplanner.feature.daystudy.presentation.model.DayStudyCardUiModel
import com.quare.bibleplanner.feature.daystudy.presentation.model.DayStudyGenerationError
import com.quare.bibleplanner.feature.daystudy.presentation.model.DayStudyRouteUiAction
import com.quare.bibleplanner.feature.daystudy.presentation.model.DayStudyRouteUiEvent
import com.quare.bibleplanner.feature.daystudy.presentation.model.DayStudyRouteUiState
import com.quare.bibleplanner.feature.daystudy.presentation.model.DayStudyUiAction
import com.quare.bibleplanner.feature.daystudy.presentation.model.DayStudyUiEvent
import com.quare.bibleplanner.feature.daystudy.presentation.model.DayStudyUiState
import software.quare.loadable.valueOrNull

internal class StudyMapper {
    fun mapCard(state: DayStudyUiState): DayStudyCardState = DayStudyCardState(
        offer = state.card.valueOrNull()?.let(::mapOffer),
        phase = state.generation?.currentPhaseIndex,
        isOpening = state.isOpeningStudy,
    )

    // Why: null for a study that was seen, which no ViewModel follows: see dismissReadyNotice.
    fun mapCardEventOrNull(event: DayStudyCardEvent): DayStudyUiEvent? = when (event) {
        DayStudyCardEvent.Open -> DayStudyUiEvent.OnCardClick
        DayStudyCardEvent.Seen -> null
    }

    // Why: null for what only navigates, which Navigator.follow does.
    fun mapCardActionOrNull(action: DayStudyUiAction): StudyNotice? = when (action) {
        DayStudyUiAction.NavigateToStudy,
        DayStudyUiAction.NavigateToLoginWarning,
        DayStudyUiAction.NavigateToPaywall,
        -> null

        DayStudyUiAction.ShowOffline -> StudyNotice.Offline

        is DayStudyUiAction.ShowWaitForGenerations -> StudyNotice.Wait(action.count)
    }

    fun mapDayStudy(state: DayStudyRouteUiState): DayStudyState = DayStudyState(
        passageLabel = state.passageLabel,
        offer = state.card.valueOrNull()?.let(::mapOffer),
        phase = state.generation?.currentPhaseIndex,
        error = when (state.generationError) {
            null -> null

            // Why: the Windows texts for the server's side come with its own connection messages.
            DayStudyGenerationError.GENERIC,
            DayStudyGenerationError.SERVER,
            DayStudyGenerationError.UNCONFIRMED,
            DayStudyGenerationError.SLOW_NETWORK,
            DayStudyGenerationError.CAPTIVE_PORTAL,
            DayStudyGenerationError.WRONG_CLOCK,
            -> StudyError.Generic

            DayStudyGenerationError.OFFLINE -> StudyError.Offline
        },
        study = state.openStudy?.let(::mapDayContent),
        isOpening = state.isOpeningStudy,
    )

    // Why: null for going back, which the ViewModel leaves to its UI.
    fun mapDayStudyEventOrNull(event: DayStudyEvent): DayStudyRouteUiEvent? = when (event) {
        DayStudyEvent.Open -> DayStudyRouteUiEvent.OnCardClick
        DayStudyEvent.Retry -> DayStudyRouteUiEvent.OnRetryClick
        DayStudyEvent.AskAi -> DayStudyRouteUiEvent.OnAskAiClick
        DayStudyEvent.Back -> null
    }

    fun mapDayStudyAction(action: DayStudyRouteUiAction): StudyNotice = when (action) {
        DayStudyRouteUiAction.ShowLimitReached -> StudyNotice.LimitReached
        is DayStudyRouteUiAction.ShowWaitForGenerations -> StudyNotice.Wait(action.count)
    }

    fun mapChapterStudy(state: ChapterStudyUiState): ChapterStudyState {
        val content = state.content
        val notGenerated = content as? ChapterStudyContentUiState.NotGenerated
        return ChapterStudyState(
            bookId = state.bookId.name,
            chapterNumber = state.chapterNumber,
            offer = notGenerated?.hero?.let(::mapHero),
            isStarting = notGenerated?.isStarting == true,
            phase = (content as? ChapterStudyContentUiState.Generating)?.currentPhaseIndex,
            error = (content as? ChapterStudyContentUiState.Failed)?.let { failed ->
                if (failed.cause == ConnectionFailureCause.OFFLINE) StudyError.Offline else StudyError.Generic
            },
            study = (content as? ChapterStudyContentUiState.Loaded)?.let { loaded ->
                mapChapterContent(
                    study = loaded.study,
                    keyVerseText = loaded.keyVerseText,
                )
            },
        )
    }

    // Why: null for going back, which the ViewModel leaves to its UI, and for a row the study no longer has.
    fun mapChapterStudyEventOrNull(
        event: ChapterStudyEvent,
        state: ChapterStudyUiState,
    ): ChapterStudyUiEvent? {
        val study = (state.content as? ChapterStudyContentUiState.Loaded)?.study
        return when (event) {
            ChapterStudyEvent.Generate -> ChapterStudyUiEvent.OnGenerateClick

            ChapterStudyEvent.Retry -> ChapterStudyUiEvent.OnRetryClick

            ChapterStudyEvent.AskAi -> ChapterStudyUiEvent.OnAskAiClick

            is ChapterStudyEvent.OpenSection ->
                study?.outline?.getOrNull(event.index)?.let(ChapterStudyUiEvent::OnOutlineSectionClick)

            is ChapterStudyEvent.OpenReference ->
                study?.crossReferences?.getOrNull(event.index)?.let(ChapterStudyUiEvent::OnCrossReferenceClick)

            ChapterStudyEvent.ShareKeyVerse -> ChapterStudyUiEvent.OnShareKeyVerseClick

            ChapterStudyEvent.Back -> null
        }
    }

    private fun mapOffer(card: DayStudyCardUiModel): StudyOfferState {
        val quota = card.quota.valueOrNull()
        val kind = when (card.mode) {
            null -> StudyOfferKind.Unknown
            DayStudyCardMode.GENERATE -> StudyOfferKind.Generate
            DayStudyCardMode.VIEW -> StudyOfferKind.View
            DayStudyCardMode.LOCKED -> StudyOfferKind.Locked
        }
        return StudyOfferState(
            kind = kind,
            isPro = card.isPro,
            remainingFree = quota?.remainingFree?.takeIf { card.mode == DayStudyCardMode.GENERATE && !card.isPro },
            freeLimit = quota?.freeLimit,
        )
    }

    private fun mapHero(hero: ChapterStudyHeroUiModel): StudyOfferState = StudyOfferState(
        kind = if (hero.isLocked) StudyOfferKind.Locked else StudyOfferKind.Generate,
        isPro = hero.isPro,
        remainingFree = hero.quota
            ?.takeUnless { quota -> hero.isPro || hero.isLocked || quota.isUnlocked }
            ?.remainingFree,
        freeLimit = hero.quota?.freeLimit,
    )

    private fun mapDayContent(study: DayStudyModel): DayStudyContentState = DayStudyContentState(
        overview = study.overview,
        chapters = study.chapterSummaries.map { chapter ->
            StudyEntryState(
                title = chapter.title,
                text = chapter.body,
            )
        },
        takeaways = study.takeaways,
        context = study.context.body,
        facts = study.context.facts.map { fact ->
            StudyEntryState(
                title = fact.label,
                text = fact.value,
            )
        },
        questions = study.commonQuestions.map { question ->
            StudyEntryState(
                title = question.question,
                text = question.answer,
            )
        },
    )

    private fun mapChapterContent(
        study: ChapterStudyModel,
        keyVerseText: String?,
    ): ChapterStudyContentState = ChapterStudyContentState(
        summary = study.summary,
        context = study.context,
        outline = study.outline.map { section ->
            OutlineSectionState(
                startVerse = section.startVerse,
                endVerse = section.endVerse,
                title = section.title,
            )
        },
        peopleAndPlaces = study.peopleAndPlaces,
        keyVerse = study.keyVerse?.let { keyVerse ->
            KeyVerseState(
                startVerse = keyVerse.startVerse,
                endVerse = keyVerse.endVerse,
                note = keyVerse.note,
                text = keyVerseText,
            )
        },
        references = study.crossReferences.map { reference ->
            StudyReferenceState(
                bookId = reference.bookId.name,
                chapterNumber = reference.chapterNumber,
                startVerse = reference.startVerse,
                endVerse = reference.endVerse,
            )
        },
        questions = study.reflectionQuestions,
    )
}
