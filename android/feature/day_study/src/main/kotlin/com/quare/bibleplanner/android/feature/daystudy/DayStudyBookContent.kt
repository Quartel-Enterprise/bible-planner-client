package com.quare.bibleplanner.android.feature.daystudy

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.PagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.quare.bibleplanner.android.designsystem.fold.BookHalvesLayout
import com.quare.bibleplanner.android.designsystem.fold.WindowFoldPaneSplit
import com.quare.bibleplanner.core.daystudy.domain.model.DayStudyModel
import com.quare.bibleplanner.feature.daystudy.presentation.model.DayStudyTab

private val readingTopPadding = 16.dp

// Why: opened like a book the study splits as it does standing like a laptop: the text on one page, the cards on the other.
@Composable
internal fun DayStudyBookContent(
    split: WindowFoldPaneSplit,
    startInset: Dp,
    openStudy: DayStudyModel?,
    pagerState: PagerState,
    pendingContent: @Composable () -> Unit,
    reportedTabs: Set<DayStudyTab>,
    onAskAiClick: () -> Unit,
    onReportClick: (DayStudyTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    BookHalvesLayout(
        split = split,
        startInset = startInset,
        modifier = modifier,
        end = {
            openStudy?.let { study ->
                DayStudyControlsColumn(
                    study = study,
                    pagerState = pagerState,
                    reportedTabs = reportedTabs,
                    isSummaryInColumns = false,
                    onAskAiClick = onAskAiClick,
                    onReportClick = onReportClick,
                )
            }
        },
    ) {
        if (openStudy == null) {
            pendingContent()
        } else {
            val tab = DayStudyTab.entries[pagerState.currentPage]
            // Why: each tab's text starts at its top instead of where the previous one was scrolled to.
            key(tab) {
                Box(modifier = Modifier.padding(top = readingTopPadding)) {
                    DayStudyReadingColumn(
                        study = openStudy,
                        tab = tab,
                    )
                }
            }
        }
    }
}
