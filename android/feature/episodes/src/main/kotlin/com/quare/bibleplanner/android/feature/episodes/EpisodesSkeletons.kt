package com.quare.bibleplanner.android.feature.episodes

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.quare.bibleplanner.android.designsystem.fold.FoldListColumns
import com.quare.bibleplanner.android.designsystem.fold.foldListColumnSpacing
import com.quare.bibleplanner.android.designsystem.fold.foldListSidePadding
import com.quare.bibleplanner.android.designsystem.fold.toArrangement
import com.quare.bibleplanner.android.designsystem.list.createSegmentedListItemShape
import com.quare.bibleplanner.android.designsystem.list.segmentedListGap
import com.quare.bibleplanner.android.designsystem.skeleton.SkeletonBox
import com.valentinilk.shimmer.ShimmerBounds
import com.valentinilk.shimmer.rememberShimmer
import com.valentinilk.shimmer.shimmer

private const val ART_ASPECT_RATIO = 16f / 9f
private const val SERIES_ROW_COUNT = 6
private const val EPISODE_ROW_COUNT = 5
private val skeletonMaxWidth = 800.dp
private val seriesThumbnailWidth = 88.dp
private val artShape = RoundedCornerShape(12.dp)
private val lineShape = RoundedCornerShape(4.dp)
private val lineHeight = 12.dp
private val titleLineHeight = 16.dp

// Why: blocks where the series rows will be, so the tab keeps its shape while the catalog loads instead of a spinner.
@Composable
internal fun EpisodesListSkeleton(
    foldColumns: FoldListColumns?,
    modifier: Modifier = Modifier,
) {
    EpisodesSkeletonColumn(
        modifier = if (foldColumns == null) {
            modifier.widthIn(max = skeletonMaxWidth)
        } else {
            modifier
        },
        startPadding = foldColumns?.startPadding ?: foldListSidePadding,
        endPadding = foldColumns?.endPadding ?: foldListSidePadding,
    ) {
        SkeletonBox(
            shape = lineShape,
            modifier = Modifier
                .padding(horizontal = 8.dp)
                .width(96.dp)
                .height(lineHeight),
        )
        if (foldColumns == null) {
            SkeletonRowsColumn(
                count = SERIES_ROW_COUNT,
                thumbnailWidth = seriesThumbnailWidth,
            )
        } else {
            Row(horizontalArrangement = foldColumns.toArrangement(foldListColumnSpacing)) {
                repeat(FOLD_COLUMN_COUNT) {
                    SkeletonRowsColumn(
                        modifier = Modifier.weight(1f),
                        count = SERIES_ROW_COUNT,
                        thumbnailWidth = seriesThumbnailWidth,
                    )
                }
            }
        }
    }
}

// Why: the header and the first episode rows of a series page, where they will be once it loads.
@Composable
internal fun EpisodeSeriesSkeleton(modifier: Modifier = Modifier) {
    EpisodesSkeletonColumn(
        modifier = modifier.widthIn(max = skeletonMaxWidth),
        startPadding = foldListSidePadding,
        endPadding = foldListSidePadding,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            SkeletonBox(
                shape = artShape,
                modifier = Modifier
                    .width(144.dp)
                    .aspectRatio(ART_ASPECT_RATIO),
            )
            SkeletonLinesColumn(titleWidth = 120.dp)
        }
        SkeletonBox(
            modifier = Modifier
                .fillMaxWidth()
                .height(4.dp),
        )
        SkeletonBox(
            modifier = Modifier
                .fillMaxWidth()
                .height(40.dp),
        )
        SkeletonRowsColumn(
            count = EPISODE_ROW_COUNT,
            thumbnailWidth = 112.dp,
        )
    }
}

@Composable
private fun EpisodesSkeletonColumn(
    modifier: Modifier,
    startPadding: Dp,
    endPadding: Dp,
    content: @Composable () -> Unit,
) {
    val shimmer = rememberShimmer(shimmerBounds = ShimmerBounds.Window)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(
                start = startPadding,
                top = 8.dp,
                end = endPadding,
            ).shimmer(customShimmer = shimmer)
            .clearAndSetSemantics { progressBarRangeInfo = ProgressBarRangeInfo.Indeterminate },
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        content()
    }
}

@Composable
private fun SkeletonRowsColumn(
    count: Int,
    thumbnailWidth: Dp,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(segmentedListGap),
    ) {
        repeat(count) { index ->
            // Why: the row's own container, so the blocks sit on the same surface the loaded rows will.
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(
                        createSegmentedListItemShape(
                            index = index,
                            count = count,
                        ),
                    ).background(MaterialTheme.colorScheme.surfaceContainerLow)
                    .padding(
                        start = 12.dp,
                        top = 10.dp,
                        end = 8.dp,
                        bottom = 10.dp,
                    ),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                SkeletonBox(
                    shape = artShape,
                    modifier = Modifier
                        .width(thumbnailWidth)
                        .aspectRatio(ART_ASPECT_RATIO),
                )
                SkeletonLinesColumn(titleWidth = 140.dp)
            }
        }
    }
}

@Composable
private fun SkeletonLinesColumn(titleWidth: Dp) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SkeletonBox(
            shape = lineShape,
            modifier = Modifier
                .width(titleWidth)
                .height(titleLineHeight),
        )
        SkeletonBox(
            shape = lineShape,
            modifier = Modifier
                .width(titleWidth * 2 / 3)
                .height(lineHeight),
        )
    }
}
