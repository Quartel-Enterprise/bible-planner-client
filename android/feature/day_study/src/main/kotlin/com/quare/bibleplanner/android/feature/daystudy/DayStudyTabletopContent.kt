package com.quare.bibleplanner.android.feature.daystudy

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.quare.bibleplanner.android.designsystem.fold.TabletopHalvesLayout
import com.quare.bibleplanner.android.designsystem.fold.WindowFold
import com.quare.bibleplanner.android.designsystem.study.AiDisclaimerText
import com.quare.bibleplanner.android.designsystem.study.AiReportButton
import com.quare.bibleplanner.core.daystudy.domain.model.DayStudyModel
import com.quare.bibleplanner.feature.daystudy.presentation.model.DayStudyTab
import com.quare.bibleplanner.android.designsystem.R as DesignSystemR

private val halfPadding = 24.dp
private val columnSpacing = 16.dp

/*
 * Why: on a foldable standing like a laptop the upright half holds what is read (the text of the tab in view) and
 * the half lying flat what is touched: Back, the tabs and the cards that open. A study that isn't there yet shows
 * its progress above, and its offer or its error, which have a button, below.
 */
@Composable
internal fun DayStudyTabletopContent(
    fold: WindowFold,
    passageLabel: String?,
    openStudy: DayStudyModel?,
    pagerState: PagerState,
    isPendingRead: Boolean,
    pendingContent: @Composable () -> Unit,
    reportedTabs: Set<DayStudyTab>,
    onAskAiClick: () -> Unit,
    onReportClick: (DayStudyTab) -> Unit,
    onNavigateBack: () -> Unit,
) {
    TabletopHalvesLayout(
        fold = fold,
        yieldsToKeyboard = false,
        reading = {
            Column(modifier = Modifier.fillMaxSize()) {
                DayStudyHeader(
                    passageLabel = openStudy?.passageLabel ?: passageLabel,
                    showIcon = true,
                    modifier = Modifier.padding(
                        start = halfPadding,
                        top = 16.dp,
                        end = halfPadding,
                        bottom = 12.dp,
                    ),
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                ) {
                    if (openStudy != null) {
                        DayStudyTabReadingContent(
                            study = openStudy,
                            pagerState = pagerState,
                        )
                    } else if (isPendingRead) {
                        pendingContent()
                    }
                }
            }
        },
        controls = {
            Row {
                IconButton(
                    onClick = onNavigateBack,
                    modifier = Modifier.padding(start = 12.dp),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = stringResource(DesignSystemR.string.study_back),
                    )
                }
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
            ) {
                if (openStudy != null) {
                    DayStudyControlsColumn(
                        study = openStudy,
                        pagerState = pagerState,
                        reportedTabs = reportedTabs,
                        isSummaryInColumns = true,
                        onAskAiClick = onAskAiClick,
                        onReportClick = onReportClick,
                    )
                } else if (!isPendingRead) {
                    pendingContent()
                }
            }
        },
    )
}

// Why: the text of the tab in view, for the upright half of a laptop and for the first page of a book.
@Composable
internal fun DayStudyTabReadingContent(
    study: DayStudyModel,
    pagerState: PagerState,
) {
    val tab = DayStudyTab.entries[pagerState.currentPage]
    // Why: each tab's text starts at its top instead of where the previous one was scrolled to.
    key(tab) {
        DayStudyReadingColumn(
            study = study,
            tab = tab,
        )
    }
}

@Composable
private fun DayStudyReadingColumn(
    study: DayStudyModel,
    tab: DayStudyTab,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(
                start = halfPadding,
                end = halfPadding,
                bottom = 16.dp,
            ),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        when (tab) {
            DayStudyTab.SUMMARY -> ReadingText(text = study.overview)

            DayStudyTab.CONTEXT -> {
                ContextTitleRow()
                ReadingText(text = study.context.body)
            }

            DayStudyTab.QUESTIONS -> {
                QuestionsTitleRow()
                AiDisclaimerText()
            }
        }
    }
}

@Composable
private fun ReadingText(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodyLarge,
    )
}

// Why: half a book has no room for the summary in two columns, so there the takeaways follow the chapters.
@Composable
internal fun DayStudyControlsColumn(
    study: DayStudyModel,
    pagerState: PagerState,
    reportedTabs: Set<DayStudyTab>,
    isSummaryInColumns: Boolean,
    onAskAiClick: () -> Unit,
    onReportClick: (DayStudyTab) -> Unit,
) {
    Column(modifier = Modifier.fillMaxSize()) {
        DayStudyTabRow(pagerState = pagerState)
        DayStudyPagerContent(
            pagerState = pagerState,
            pagePadding = PaddingValues(
                horizontal = halfPadding,
                vertical = 16.dp,
            ),
            pageMaxWidth = Dp.Unspecified,
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
        ) { tab ->
            when (tab) {
                DayStudyTab.SUMMARY -> if (isSummaryInColumns) {
                    Row(horizontalArrangement = Arrangement.spacedBy(columnSpacing)) {
                        Column(modifier = Modifier.weight(1f)) { ChapterSummariesColumn(study = study) }
                        Column(modifier = Modifier.weight(1f)) { TakeawaysSurface(takeaways = study.takeaways) }
                    }
                } else {
                    ChapterSummariesColumn(study = study)
                    Spacer(modifier = Modifier.height(14.dp))
                    TakeawaysSurface(takeaways = study.takeaways)
                }

                DayStudyTab.CONTEXT -> FactsSurface(facts = study.context.facts)

                DayStudyTab.QUESTIONS -> QuestionsColumn(
                    questions = study.commonQuestions,
                    passageLabel = study.passageLabel,
                    onAskAiClick = onAskAiClick,
                )
            }
            // Why: on the questions tab the disclaimer is already what the other half shows.
            if (tab != DayStudyTab.QUESTIONS) {
                Spacer(modifier = Modifier.height(14.dp))
                AiDisclaimerText()
            }
            AiReportButton(
                isReported = tab in reportedTabs,
                onClick = { onReportClick(tab) },
                modifier = Modifier.padding(top = 8.dp),
                isOutlined = true,
            )
        }
    }
}
