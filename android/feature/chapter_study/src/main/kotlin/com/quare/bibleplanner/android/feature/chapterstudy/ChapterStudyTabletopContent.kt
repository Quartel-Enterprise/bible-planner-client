package com.quare.bibleplanner.android.feature.chapterstudy

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.quare.bibleplanner.android.designsystem.fold.TabletopHalvesLayout
import com.quare.bibleplanner.android.designsystem.fold.WindowFold
import com.quare.bibleplanner.android.designsystem.study.AiStudyTitleText
import com.quare.bibleplanner.feature.chapterstudy.presentation.model.ChapterStudyContentUiState
import com.quare.bibleplanner.feature.chapterstudy.presentation.model.ChapterStudyUiEvent
import com.quare.bibleplanner.feature.chapterstudy.presentation.model.ChapterStudyUiState
import com.quare.bibleplanner.android.designsystem.R as DesignSystemR

// Why: the margin of a foldable's half, standing like a laptop or opened like a book.
internal val halfPadding = 24.dp
private val columnSpacing = 24.dp

/*
 * Why: on a foldable standing like a laptop the upright half holds what is read (the summary and the context) and
 * the half lying flat what is touched: the outline, the verses and references to open, and the bar with Back and the
 * chat. A study that isn't there yet shows its progress above and its button below.
 */
@Composable
internal fun ChapterStudyTabletopContent(
    fold: WindowFold,
    state: ChapterStudyUiState,
    chapterLabel: String,
    onEvent: (ChapterStudyUiEvent) -> Unit,
    onNavigateBack: () -> Unit,
) {
    val content = state.content
    val loaded = content as? ChapterStudyContentUiState.Loaded
    TabletopHalvesLayout(
        fold = fold,
        yieldsToKeyboard = false,
        reading = {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = halfPadding),
            ) {
                AiStudyTitleText(
                    text = stringResource(R.string.chapter_study_title),
                    modifier = Modifier.padding(top = 16.dp),
                )
                Text(
                    text = chapterLabel,
                    modifier = Modifier.padding(bottom = 12.dp),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                ) {
                    when {
                        loaded != null -> Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState())
                                .padding(bottom = 16.dp),
                        ) {
                            ChapterStudyLeadSection(
                                study = loaded.study,
                                isSummaryCollapsible = false,
                            )
                        }

                        content.isProgress() -> ChapterStudyStateContent(
                            state = state,
                            chapterLabel = chapterLabel,
                            onEvent = onEvent,
                        )
                    }
                }
            }
        },
        controls = {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
            ) {
                when {
                    loaded != null -> ChapterStudyTabletopSectionsRow(
                        state = state,
                        content = loaded,
                        onEvent = onEvent,
                    )

                    !content.isProgress() -> ChapterStudyStateContent(
                        state = state,
                        chapterLabel = chapterLabel,
                        onEvent = onEvent,
                    )
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        horizontal = 12.dp,
                        vertical = 8.dp,
                    ),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onNavigateBack) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = stringResource(DesignSystemR.string.study_back),
                    )
                }
                Spacer(modifier = Modifier.weight(1f))
                if (loaded != null) {
                    ChapterStudyChatButton(
                        isTonal = false,
                        onClick = { onEvent(ChapterStudyUiEvent.OnAskAiClick) },
                    )
                }
            }
        },
    )
}

// Why: a study on its way has nothing to touch, so its skeleton and its phases are read in the upright half.
private fun ChapterStudyContentUiState.isProgress(): Boolean =
    this is ChapterStudyContentUiState.Loading || this is ChapterStudyContentUiState.Generating

@Composable
private fun ChapterStudyTabletopSectionsRow(
    state: ChapterStudyUiState,
    content: ChapterStudyContentUiState.Loaded,
    onEvent: (ChapterStudyUiEvent) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(
                start = halfPadding,
                end = halfPadding,
                bottom = 16.dp,
            ),
        horizontalArrangement = Arrangement.spacedBy(columnSpacing),
    ) {
        Column(modifier = Modifier.weight(1f)) {
            ChapterStudyStructureSection(
                state = state,
                content = content,
                onEvent = onEvent,
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            ChapterStudyFollowUpSection(
                content = content,
                onEvent = onEvent,
            )
        }
    }
}
