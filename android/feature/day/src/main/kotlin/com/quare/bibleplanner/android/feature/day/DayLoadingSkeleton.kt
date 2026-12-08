package com.quare.bibleplanner.android.feature.day

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.quare.bibleplanner.android.designsystem.list.segmentedListOuterCorner

private const val PULSE_MILLIS = 900
private const val PULSE_MIN_ALPHA = 0.4f
private val passagesSkeletonHeight = 140.dp
private val notesSkeletonHeight = 120.dp

// Why: the dialog puts the passages above its actions, and its blocks hold them there so nothing jumps on load.
@Composable
internal fun DayLoadingSkeleton(
    isDialog: Boolean,
    modifier: Modifier = Modifier,
) {
    val pulse = rememberDaySkeletonPulse()
    // Why: the same padding outside the width cap as the loaded list, so the blocks don't change width on load.
    Box(
        modifier = modifier.padding(
            start = 16.dp,
            end = 16.dp,
            top = 4.dp,
        ),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = narrowContentMaxWidth)
                .fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(daySectionGap),
        ) {
            BlockSkeleton(
                pulse = pulse,
                height = dayStudyCardSkeletonHeight,
            )
            if (isDialog) {
                BlockSkeleton(
                    pulse = pulse,
                    height = passagesSkeletonHeight,
                )
                BlockSkeleton(
                    pulse = pulse,
                    height = dayActionButtonMinHeight,
                )
            } else {
                BlockSkeleton(
                    pulse = pulse,
                    height = dayActionButtonMinHeight,
                )
                BlockSkeleton(
                    pulse = pulse,
                    height = passagesSkeletonHeight,
                )
            }
            BlockSkeleton(
                pulse = pulse,
                height = dayRowMinHeight,
            )
            BlockSkeleton(
                pulse = pulse,
                height = notesSkeletonHeight,
            )
        }
    }
}

// Why: each block stands for one group of the loaded day, as a single surface with the segmented list's corners.
@Composable
private fun BlockSkeleton(
    pulse: () -> Float,
    height: Dp,
) {
    DaySkeletonBox(
        pulse = pulse,
        modifier = Modifier
            .fillMaxWidth()
            .height(height),
        shape = RoundedCornerShape(segmentedListOuterCorner),
    )
}

@Composable
internal fun DaySkeletonBox(
    pulse: () -> Float,
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(4.dp),
) {
    Box(
        modifier = modifier
            .graphicsLayer { alpha = pulse() }
            .background(
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                shape = shape,
            ),
    )
}

// Why: one transition drives every box of a skeleton, instead of one animation per box drawing the same pulse.
@Composable
internal fun rememberDaySkeletonPulse(): () -> Float {
    val pulse = rememberInfiniteTransition(label = "day_skeleton").animateFloat(
        initialValue = 1f,
        targetValue = PULSE_MIN_ALPHA,
        animationSpec = infiniteRepeatable(
            animation = tween(PULSE_MILLIS),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "day_skeleton_alpha",
    )
    return remember(pulse) { { pulse.value } }
}
