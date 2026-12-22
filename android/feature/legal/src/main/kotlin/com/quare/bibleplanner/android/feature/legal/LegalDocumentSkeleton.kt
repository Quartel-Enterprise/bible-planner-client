package com.quare.bibleplanner.android.feature.legal

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.quare.bibleplanner.android.designsystem.skeleton.SkeletonBox
import com.valentinilk.shimmer.ShimmerBounds
import com.valentinilk.shimmer.rememberShimmer
import com.valentinilk.shimmer.shimmer

private const val SKELETON_SECTIONS = 3
private const val SKELETON_LINES = 4
private val lineShape = RoundedCornerShape(8.dp)

// Why: the text before the device ever saved it: the date, then sections of a title over lines.
@Composable
internal fun LegalDocumentSkeleton(modifier: Modifier = Modifier) {
    val shimmer = rememberShimmer(shimmerBounds = ShimmerBounds.Window)
    Column(
        modifier = modifier.shimmer(customShimmer = shimmer),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        SkeletonBox(
            modifier = Modifier.fillMaxWidth(0.5f).height(14.dp),
            shape = lineShape,
        )
        repeat(SKELETON_SECTIONS) {
            Spacer(modifier = Modifier.height(12.dp))
            SkeletonBox(
                modifier = Modifier.fillMaxWidth(0.6f).height(22.dp),
                shape = lineShape,
            )
            repeat(SKELETON_LINES) {
                SkeletonBox(
                    modifier = Modifier.fillMaxWidth().height(14.dp),
                    shape = lineShape,
                )
            }
            SkeletonBox(
                modifier = Modifier.fillMaxWidth(0.7f).height(14.dp),
                shape = lineShape,
            )
        }
    }
}
