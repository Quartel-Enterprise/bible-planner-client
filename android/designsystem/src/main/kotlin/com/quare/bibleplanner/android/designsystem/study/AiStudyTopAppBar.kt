package com.quare.bibleplanner.android.designsystem.study

import androidx.compose.foundation.layout.Column
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import com.quare.bibleplanner.android.designsystem.R
import com.quare.bibleplanner.android.designsystem.fold.BookTopBarEndSpacer
import com.quare.bibleplanner.android.designsystem.fold.WindowFoldPaneSplit
import com.quare.bibleplanner.android.designsystem.insets.asStable

/*
 * Why: the day and chapter studies share one bar, so what keeps its title off the hinge is in one place. Half a bar has
 * no room for a title that wraps, since its height is fixed, so there each line ends in an ellipsis.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AiStudyTopAppBar(
    title: String,
    label: String?,
    bookSplit: WindowFoldPaneSplit?,
    onNavigateBack: () -> Unit,
) {
    val maxLines = if (bookSplit == null) Int.MAX_VALUE else 1
    TopAppBar(
        title = {
            Column {
                AiStudyTitleText(
                    text = title,
                    maxLines = maxLines,
                )
                label?.let { safeLabel ->
                    Text(
                        text = safeLabel,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        overflow = TextOverflow.Ellipsis,
                        maxLines = maxLines,
                    )
                }
            }
        },
        navigationIcon = {
            IconButton(onClick = onNavigateBack) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = stringResource(R.string.study_back),
                )
            }
        },
        actions = { bookSplit?.let { split -> BookTopBarEndSpacer(split) } },
        // Why: CMP-10789 crashes on unattached insets when Nav3 moves a screen between scenes.
        windowInsets = TopAppBarDefaults.windowInsets.asStable(),
    )
}
