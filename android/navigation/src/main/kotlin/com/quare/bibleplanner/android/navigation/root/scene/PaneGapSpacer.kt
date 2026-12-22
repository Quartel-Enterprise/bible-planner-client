package com.quare.bibleplanner.android.navigation.root.scene

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

// Why: a foldable with one continuous screen has a hinge of no width, and the panes still need a line apart.
@Composable
internal fun PaneGapSpacer(split: StudyPanelFoldSplit?) {
    if (split != null && split.gap > 0.dp) {
        Spacer(modifier = Modifier.width(split.gap))
    } else {
        VerticalDivider()
    }
}
