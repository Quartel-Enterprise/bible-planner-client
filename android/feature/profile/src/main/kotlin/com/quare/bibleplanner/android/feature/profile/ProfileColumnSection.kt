package com.quare.bibleplanner.android.feature.profile

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import com.quare.bibleplanner.android.designsystem.list.ListSectionTops

/*
 * Why: a section of the two columns with its key, so the columns and the key of the item that holds them come from one
 * list. A section that is only shown sometimes keeps its key in it, since a new key would compose the columns again.
 */
internal class ProfileColumnSection(
    val key: String,
    val isShown: Boolean = true,
    val content: @Composable () -> Unit,
)

@Composable
internal fun ProfileSectionsColumn(
    sections: List<ProfileColumnSection>,
    sectionTops: ListSectionTops,
    isLeading: Boolean,
    spacing: Dp,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(spacing),
    ) {
        sections.filter(ProfileColumnSection::isShown).forEach { section ->
            Box(
                modifier = sectionTops.track(
                    key = section.key,
                    isLeading = isLeading,
                ),
            ) {
                section.content()
            }
        }
    }
}
