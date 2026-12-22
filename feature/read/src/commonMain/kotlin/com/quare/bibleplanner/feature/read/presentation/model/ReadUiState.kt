package com.quare.bibleplanner.feature.read.presentation.model

import com.quare.bibleplanner.core.model.plan.PlanDayLocationModel
import com.quare.bibleplanner.feature.read.domain.model.ReaderSettingsModel

data class ReadUiState(
    val header: ReadHeaderUiModel,
    val content: ReadContentUiState,
    val settings: ReaderSettingsModel,
    val isLoadingPreviousChapter: Boolean,
    val isLoadingNextChapter: Boolean,
    val dayCompletionBanner: PlanDayLocationModel?,
    val verseFocus: VerseFocusUiModel?,
    val isOpeningChapterStudy: Boolean,
    val isChapterStudyBeside: Boolean,
    // Why: only where the pane beside the text can be both open and closed; it is open while isChapterStudyBeside.
    val isStudyPaneToggleShown: Boolean,
    val chapterStudyBadge: ReadChapterStudyBadgeUiModel?,
    // Why: one per chapter on screen whose badge is known, so in vertical reading each study entry keeps its own.
    val chapterStudyBadges: List<ReadChapterStudyBadgeUiModel>,
    // Why: null while no phrase of a chapter on screen is selected, whole verses included.
    val phraseSelection: PhraseSelectionUiModel?,
    val phraseHighlightNotice: PhraseHighlightNoticeUiModel?,
    val isPhraseHintShown: Boolean,
)
