package com.quare.bibleplanner.android.feature.chapterstudy

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.quare.bibleplanner.core.chapterstudy.domain.model.ChapterStudyModel
import com.quare.bibleplanner.feature.chapterstudy.presentation.model.ChapterStudyContentUiState
import com.quare.bibleplanner.feature.chapterstudy.presentation.model.ChapterStudyUiEvent
import com.quare.bibleplanner.feature.chapterstudy.presentation.model.ChapterStudyUiState

/*
 * Why: the lead starts as low as the title of the other half's first section, and the sections end above the chat
 * button, which floats over them.
 */
private val halfPadding = 24.dp
private val leadTopPadding = 20.dp
private val sectionsBottomPadding = 96.dp

// Why: opened like a book the study's two texts fill the first half, whole, and what opens something fills the second.
@Composable
internal fun ChapterStudyBookLeadColumn(study: ChapterStudyModel) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(
                start = halfPadding,
                top = leadTopPadding,
                end = halfPadding,
                bottom = halfPadding,
            ),
    ) {
        ChapterStudyLeadSection(
            study = study,
            isSummaryCollapsible = false,
        )
    }
}

@Composable
internal fun ChapterStudyBookSectionsColumn(
    state: ChapterStudyUiState,
    content: ChapterStudyContentUiState.Loaded,
    onEvent: (ChapterStudyUiEvent) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(
                start = halfPadding,
                end = halfPadding,
                bottom = sectionsBottomPadding,
            ),
    ) {
        ChapterStudyStructureSection(
            state = state,
            content = content,
            onEvent = onEvent,
        )
        ChapterStudyFollowUpSection(
            content = content,
            onEvent = onEvent,
        )
    }
}
