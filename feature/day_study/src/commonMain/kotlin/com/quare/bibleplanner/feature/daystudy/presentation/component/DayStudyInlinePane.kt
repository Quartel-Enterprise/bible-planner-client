package com.quare.bibleplanner.feature.daystudy.presentation.component

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.quare.bibleplanner.core.daystudy.domain.model.DayStudyModel

private val contentMaxWidth = 720.dp

@Composable
internal fun DayStudyInlinePane(
    study: DayStudyModel,
    onAskAiClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        DayStudyTabbedContent(
            study = study,
            contentMaxWidth = contentMaxWidth,
            onAskAiClick = onAskAiClick,
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            contentPadding = PaddingValues(
                start = 20.dp,
                top = 10.dp,
                end = 20.dp,
                bottom = 24.dp,
            ),
        )
    }
}
